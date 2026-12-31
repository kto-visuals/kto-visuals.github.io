package kythor;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;import java.util.concurrent.*;import java.util.function.*;
import org.bukkit.*;import org.bukkit.block.*;import org.bukkit.boss.*;import org.bukkit.command.*;import org.bukkit.configuration.*;import org.bukkit.configuration.file.*;
import org.bukkit.enchantments.*;import org.bukkit.entity.*;import org.bukkit.event.*;import org.bukkit.event.Event.Result;import org.bukkit.event.block.*;import org.bukkit.event.entity.*;import org.bukkit.event.inventory.*;import org.bukkit.event.player.*;
import org.bukkit.inventory.*;import org.bukkit.inventory.meta.*;import org.bukkit.persistence.*;import org.bukkit.plugin.java.*;import org.bukkit.potion.*;
public final class Kythor extends JavaPlugin implements Listener{
 static Kythor I;static final String P="§b§lKythor §8» §f";static final Random R=new Random();
 World main,spawn;NamespacedKey DRILL;Claims claims;Mine mine;Quests quests;Kits kits;Rtp rtp;
 static final Map<String,Character> GL=new HashMap<>();
 static{String[] g={"default","aqua","hydra","triton","phonix","nebula","osiris","morph","axolot","d_admin","sponsor","tiktok","tiktok_plus","youtube","stajer","helper","moder","st_moder","spectator","ml_admin","md_admin","md_curator","kp_curator","admin","zam_owner","owner"};for(int i=0;i<g.length;i++)GL.put(g[i],(char)(0xE100+i));}
 @Override public void onEnable(){I=this;int bad=Check.run(this);if(bad>0)getLogger().severe("API: не найдено "+bad);
  DRILL=new NamespacedKey(this,"drill");main=Bukkit.getWorlds().get(0);
  spawn=Bukkit.getWorld("spawn");if(spawn==null)spawn=new WorldCreator("spawn").environment(World.Environment.NORMAL).generateStructures(false).generator(new Void()).createWorld();
  spawn.setSpawnFlags(false,false);spawn.setSpawnLocation(0,201,6);spawn.setTime(13400);spawn.setStorm(true);spawn.setWeatherDuration(Integer.MAX_VALUE);
  kits=new Kits(this);quests=new Quests(this);claims=new Claims(this);mine=new Mine(this);rtp=new Rtp(this);
  for(Listener l:new Listener[]{this,claims,mine,quests})Bukkit.getPluginManager().registerEvents(l,this);
  Bukkit.getScheduler().runTaskTimer(this,this::tick,20,5);
  Bukkit.getScheduler().runTaskTimer(this,()->{rtp.fill();mine.second();},40,20);
  Bukkit.getScheduler().runTaskTimer(this,()->{Data.saveAll();claims.save();spawn.setTime(13400);},6000,6000);
  getLogger().info("Готово: китов "+kits.all.size()+", этапов "+quests.stages.size()+", приватов "+claims.list.size()+", ошибок API "+bad);}
 @Override public void onDisable(){Data.saveAll();if(claims!=null)claims.save();if(mine!=null)mine.bar.removeAll();}
 Location spawnLoc(){return new Location(spawn,0.5,201,6.5,180,0);}
 void toSpawn(Player p){p.setFallDistance(0);p.teleportAsync(spawnLoc());}
 // прыжок за край спавна
 void tick(){for(Player p:spawn.getPlayers()){if(p.getGameMode()==GameMode.SPECTATOR)continue;Location l=p.getLocation();if(l.getY()<(l.getX()>200?172:190)){p.setFallDistance(0);rtp.go(p);}}}
 static void snd(Player p,String s,float v,float t){p.playSound(p.getLocation(),s,v,t);}
 static void msg(CommandSender s,String m){s.sendMessage(P+m);}
 static String time(long s){long d=s/86400,h=s%86400/3600,m=s%3600/60;StringBuilder b=new StringBuilder();if(d>0)b.append(d).append("д ");if(h>0)b.append(h).append("ч ");if(m>0&&d==0)b.append(m).append("м ");if(s<3600)b.append(s%60).append("с");return b.toString().trim();}
 static void give(Player p,Collection<ItemStack> l){for(ItemStack i:l)for(ItemStack r:p.getInventory().addItem(i.clone()).values())p.getWorld().dropItem(p.getLocation(),r);}
 static void money(Player p,int n){Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"essentials:eco give "+p.getName()+" "+n);}
 // ---- предмет из строки: материал|кол-во|имя|чары|метки
 static ItemStack item(String spec){String[] a=spec.split("\\|",-1);Material m=Material.matchMaterial(a[0].trim());if(m==null||m==Material.AIR)throw new IllegalArgumentException("нет предмета "+a[0]);
  ItemStack i=new ItemStack(m,a.length>1&&!a[1].isBlank()?Integer.parseInt(a[1].trim()):1);ItemMeta t=i.getItemMeta();if(a.length>2&&!a[2].isBlank())t.setDisplayName(a[2].replace('&','§'));
  if(a.length>3&&!a[3].isBlank())for(String e:a[3].split(",")){String[] q=e.trim().split(":");Enchantment n=Enchantment.getByKey(NamespacedKey.minecraft(q[0]));if(n==null)throw new IllegalArgumentException("нет чар "+q[0]);t.addEnchant(n,Integer.parseInt(q[1]),true);}
  if(a.length>4)for(String f:a[4].split(",")){f=f.trim();if(f.equals("drill")){t.getPersistentDataContainer().set(I.DRILL,PersistentDataType.INTEGER,1);t.setLore(List.of("§7Копает §b3x3","§8Присядь, чтобы копать по одному"));}
   else if(f.equals("unbreakable"))t.setUnbreakable(true);else if(f.startsWith("potion:")&&t instanceof PotionMeta pm)pm.setBasePotionType(PotionType.valueOf(f.substring(7).toUpperCase(Locale.ROOT)));}
  i.setItemMeta(t);return i;}
 static ItemStack icon(Material m,String n,String... lore){ItemStack i=new ItemStack(m);ItemMeta t=i.getItemMeta();t.setDisplayName(n);t.setLore(Arrays.asList(lore));t.addItemFlags(ItemFlag.values());i.setItemMeta(t);return i;}
 // ---- меню
 static final class Menu implements InventoryHolder{final Inventory inv;final Map<Integer,BiConsumer<Player,Boolean>> act=new HashMap<>();
  Menu(int rows,String title){inv=Bukkit.createInventory(this,rows*9,title);}
  public Inventory getInventory(){return inv;}
  Menu set(int s,ItemStack i,BiConsumer<Player,Boolean> a){inv.setItem(s,i);if(a!=null)act.put(s,a);return this;}
  Menu frame(Material a,Material b){int n=inv.getSize();for(int i=0;i<n;i++){int c=i%9;if(i<9||i>=n-9||c==0||c==8)inv.setItem(i,icon((i+i/9)%2==0?a:b," "));}return this;}
  void open(Player p){p.openInventory(inv);snd(p,"minecraft:ui.button.click",.4f,1.4f);}}
 @EventHandler public void click(InventoryClickEvent e){if(!(e.getInventory().getHolder() instanceof Menu m))return;e.setCancelled(true);BiConsumer<Player,Boolean> a=m.act.get(e.getRawSlot());if(a!=null&&e.getWhoClicked() instanceof Player p)Bukkit.getScheduler().runTask(this,()->a.accept(p,e.isRightClick()));}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getInventory().getHolder() instanceof Menu)e.setCancelled(true);}
 static BiConsumer<Player,Boolean> run(String c){return(p,r)->{p.closeInventory();p.performCommand(c);};}
 void mainMenu(Player p){Menu m=new Menu(5,"§8Kythor · меню").frame(Material.LIGHT_BLUE_STAINED_GLASS_PANE,Material.WHITE_STAINED_GLASS_PANE);
  m.set(11,icon(Material.ENDER_PEARL,"§b§lСлучайная телепортация","§7Мгновенно в новую точку мира","","§e▶ /rtp"),run("rtp"));
  m.set(13,icon(Material.CHEST,"§a§lКиты","§7Наборы вещей и донат-киты","","§e▶ /kits"),(q,r)->kits.menu(q));
  m.set(15,icon(Material.WRITABLE_BOOK,"§6§lЗадания Джамшута","§7Этап: §f"+Math.min(Data.of(p).stage+1,quests.stages.size())+"§7 из §f"+quests.stages.size(),"","§e▶ /jamshut"),(q,r)->quests.menu(q));
  m.set(20,icon(Material.DIAMOND_PICKAXE,"§3§lАвтошахта","§7Сейчас: "+mine.cur.name,"§7Обновление через §f"+time(mine.left),"§cТам можно драться!","","§e▶ /mine"),run("mine"));
  m.set(22,icon(Material.NETHER_STAR,"§f§lСпавн","§e▶ /spawn"),run("spawn"));
  m.set(24,icon(Material.EMERALD_BLOCK,"§2§lПриваты","§7Поставь ценный блок - и земля твоя","","§e▶ /privat"),(q,r)->claims.menu(q));
  m.set(30,icon(Material.RED_BED,"§d§lДома","§7/sethome имя, /home имя"),run("home"));
  m.set(32,icon(Material.BOOK,"§e§lПравила"),run("rules"));m.open(p);}
 // ---- команды
 @Override public boolean onCommand(CommandSender s,Command c,String l,String[] a){String n=c.getName();
  if(n.equals("kythor")){if(!s.hasPermission("kythor.admin")){msg(s,"§cНет прав.");return true;}
   if(a.length>0)switch(a[0]){case"mine"->{mine.reset();msg(s,"Шахта обновляется.");return true;}
    case"resetkd"->{Player t=a.length>1?Bukkit.getPlayer(a[1]):null;if(t==null){msg(s,"§cИгрок не в сети.");return true;}Data.of(t).kd.clear();Data.of(t).dirty=true;msg(s,"Кулдауны сброшены: "+t.getName());return true;}
    case"reload"->{kits=new Kits(this);quests.load();msg(s,"Киты и задания перечитаны.");return true;}
    case"status"->{msg(s,"точек RTP: "+rtp.pool.size()+", шахта: "+mine.cur.name+"§f через "+time(mine.left)+", осталось блоков "+mine.solid()+", приватов "+claims.list.size()+", китов "+kits.all.size()+", этапов "+quests.stages.size());return true;}}
   msg(s,"/kythor mine | resetkd ник | reload | status");return true;}
  if(!(s instanceof Player p)){s.sendMessage("Только для игроков");return true;}
  switch(n){case"rtp"->rtp.cmd(p);case"menu"->mainMenu(p);case"mine"->mine.go(p);case"jamshut"->quests.menu(p);
   case"kit","kits"->{if(a.length==0)kits.menu(p);else kits.take(p,a[0].toLowerCase(Locale.ROOT));}
   case"spawn"->{if(p.getWorld()==spawn){toSpawn(p);}else warm(p,"Телепорт на спавн",()->toSpawn(p));}
   case"privat"->claims.cmd(p,a);}
  return true;}
 @Override public List<String> onTabComplete(CommandSender s,Command c,String l,String[] a){if(a.length==1)switch(c.getName()){case"kit":case"kits":List<String> o=new ArrayList<>();for(String k:kits.all.keySet())if(k.startsWith(a[0].toLowerCase(Locale.ROOT)))o.add(k);return o;case"privat":return List.of("add","remove","list","info");case"kythor":return List.of("mine","resetkd","reload","status");}return a.length==2?null:List.of();}
 // стоять на месте 3 секунды
 final Set<UUID> warming=new HashSet<>();
 void warm(Player p,String t,Runnable r){if(!warming.add(p.getUniqueId()))return;Location a=p.getLocation();msg(p,t+" через §b3 секунды§f, не двигайся.");
  Bukkit.getScheduler().runTaskLater(this,()->{warming.remove(p.getUniqueId());if(!p.isOnline())return;Location b=p.getLocation();if(b.getWorld()!=a.getWorld()||b.distanceSquared(a)>1){msg(p,"§cТелепорт отменён: ты сдвинулся.");return;}r.run();},60);}
 // ---- вход, смерть, урон
 @EventHandler public void join(PlayerJoinEvent e){Player p=e.getPlayer();boolean first=!p.hasPlayedBefore();Location l=p.getLocation();
  if(first||l.getWorld()==main&&l.getY()>150&&Math.abs(l.getX())<110&&Math.abs(l.getZ())<80)Bukkit.getScheduler().runTaskLater(this,()->{toSpawn(p);if(first)give(p,kits.all.get("start").items);},2);}
 @EventHandler public void quit(PlayerQuitEvent e){warming.remove(e.getPlayer().getUniqueId());mine.bar.removePlayer(e.getPlayer());Data.unload(e.getPlayer().getUniqueId());}
 @EventHandler(priority=EventPriority.HIGHEST) public void respawn(PlayerRespawnEvent e){if(!e.isBedSpawn()&&!e.isAnchorSpawn())e.setRespawnLocation(spawnLoc());}
 @EventHandler(priority=EventPriority.LOW) public void dmg(EntityDamageEvent e){if(e.getEntity() instanceof Player p&&p.getWorld()==spawn&&(p.getLocation().getX()<200||e.getCause()==EntityDamageEvent.DamageCause.VOID))e.setCancelled(true);}
 @EventHandler public void food(FoodLevelChangeEvent e){if(e.getEntity().getWorld()==spawn&&e.getFoodLevel()<e.getEntity().getFoodLevel())e.setCancelled(true);}
 // ---- бур 3x3
 boolean drilling;
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void drill(BlockBreakEvent e){if(drilling)return;Player p=e.getPlayer();ItemStack i=p.getInventory().getItemInMainHand();if(i.getType()==Material.AIR||!i.hasItemMeta()||!i.getItemMeta().getPersistentDataContainer().has(DRILL,PersistentDataType.INTEGER)||p.isSneaking())return;
  BlockFace f=p.getTargetBlockFace(6);if(f==null)f=BlockFace.UP;Block c=e.getBlock();drilling=true;try{for(int a=-1;a<2;a++)for(int b=-1;b<2;b++){if(a==0&&b==0)continue;Block t=f.getModY()!=0?c.getRelative(a,0,b):f.getModX()!=0?c.getRelative(0,a,b):c.getRelative(a,b,0);
    Material m=t.getType();float h=m.getHardness();if(m.isAir()||t.isLiquid()||h<0||h>55||claims.isStone(t)||t.getState() instanceof Container)continue;if(t.getDrops(i,p).isEmpty())continue;
    BlockBreakEvent n=new BlockBreakEvent(t,p);Bukkit.getPluginManager().callEvent(n);if(n.isCancelled())continue;if(p.getGameMode()==GameMode.CREATIVE)t.setType(Material.AIR);else t.breakNaturally(i);}}finally{drilling=false;}}
 public static final class Void extends org.bukkit.generator.ChunkGenerator{
  @Override public org.bukkit.generator.BiomeProvider getDefaultBiomeProvider(org.bukkit.generator.WorldInfo w){return new Snow();}
  @Override public boolean canSpawn(World w,int x,int z){return true;}}
 public static final class Snow extends org.bukkit.generator.BiomeProvider{public Biome getBiome(org.bukkit.generator.WorldInfo w,int x,int y,int z){return Biome.SNOWY_PLAINS;}public List<Biome> getBiomes(org.bukkit.generator.WorldInfo w){return List.of(Biome.SNOWY_PLAINS);}}
}
// ================= данные игрока
final class Data{static final Map<UUID,Data> M=new HashMap<>();final File f;final Map<String,Long> kd=new HashMap<>();int stage;final Map<Integer,Integer> pr=new HashMap<>();boolean dirty;
 Data(UUID u){f=new File(Kythor.I.getDataFolder(),"data/"+u+".yml");if(f.exists()){YamlConfiguration y=YamlConfiguration.loadConfiguration(f);stage=y.getInt("stage");ConfigurationSection s=y.getConfigurationSection("kd");if(s!=null)for(String k:s.getKeys(false))kd.put(k,s.getLong(k));s=y.getConfigurationSection("progress");if(s!=null)for(String k:s.getKeys(false))pr.put(Integer.parseInt(k),s.getInt(k));}}
 static Data of(Player p){return M.computeIfAbsent(p.getUniqueId(),Data::new);}
 void save(){if(!dirty)return;YamlConfiguration y=new YamlConfiguration();y.set("stage",stage);kd.forEach((k,v)->y.set("kd."+k,v));pr.forEach((k,v)->y.set("progress."+k,v));try{y.save(f);dirty=false;}catch(IOException e){Kythor.I.getLogger().severe("Не сохранено: "+e);}}
 static void saveAll(){for(Data d:M.values())d.save();}
 static void unload(UUID u){Data d=M.remove(u);if(d!=null)d.save();}}
// ================= киты
final class Kits{static final class Kit{String id,name,rank;Material icon;long cd;List<ItemStack> items=new ArrayList<>();}
 final LinkedHashMap<String,Kit> all=new LinkedHashMap<>();
 Kits(Kythor k){YamlConfiguration y=Util.yml("kits.yml");for(String id:y.getKeys(false)){ConfigurationSection s=y.getConfigurationSection(id);Kit t=new Kit();t.id=id;t.name=s.getString("name").replace('&','§');t.rank=s.getString("rank");t.icon=Material.matchMaterial(s.getString("icon"));t.cd=(long)(s.getDouble("hours")*3600);
   for(String i:s.getStringList("items"))try{t.items.add(Kythor.item(i));}catch(Exception e){k.getLogger().severe("Кит "+id+": "+e.getMessage());}
   if(t.icon==null){k.getLogger().severe("Кит "+id+": иконка");t.icon=Material.CHEST;}all.put(id,t);}}
 boolean can(Player p,Kit t){return t.rank==null||p.hasPermission("kythor.kit."+t.id);}
 long wait(Player p,Kit t){Long l=Data.of(p).kd.get(t.id);return l==null?0:Math.max(0,(l-System.currentTimeMillis()+999)/1000);}
 void menu(Player p){Kythor.Menu m=new Kythor.Menu(6,"§8Киты Kythor").frame(Material.LIGHT_BLUE_STAINED_GLASS_PANE,Material.BLUE_STAINED_GLASS_PANE);int a=10,b=28;
  for(Kit t:all.values()){boolean c=can(p,t);long w=wait(p,t);List<String> l=new ArrayList<>();if(t.rank!=null)l.add("§fПривилегия: "+Kythor.GL.get(t.rank));l.add("§7Перезарядка: §f"+Kythor.time(t.cd));l.add("§7Предметов: §f"+t.items.size());l.add("");l.add(!c?"§c✖ Нужна привилегия":w>0?"§e⌛ Будет через "+Kythor.time(w):"§a✔ Можно забрать");l.add("");l.add("§bЛКМ §7- взять   §bПКМ §7- посмотреть");
   int s;if(t.rank==null){s=a++;if(a==17)a=19;}else{s=b++;if(b==35)b=37;}
   ItemStack i=Kythor.icon(t.icon,t.name,l.toArray(new String[0]));if(c&&w==0){ItemMeta q=i.getItemMeta();q.setEnchantmentGlintOverride(true);i.setItemMeta(q);}
   m.set(s,i,(q,r)->{if(r)view(q,t);else{take(q,t.id);menu(q);}});}
  m.set(49,Kythor.icon(Material.ARROW,"§fНазад"),(q,r)->Kythor.I.mainMenu(q));m.open(p);}
 void view(Player p,Kit t){Kythor.Menu m=new Kythor.Menu(5,"§8Просмотр: "+t.name);int i=0;for(ItemStack s:t.items)if(i<36)m.inv.setItem(i++,s);for(int j=36;j<45;j++)m.inv.setItem(j,Kythor.icon(Material.LIGHT_BLUE_STAINED_GLASS_PANE," "));m.set(38,Kythor.icon(Material.ARROW,"§fНазад"),(q,r)->menu(q));m.set(42,Kythor.icon(Material.LIME_DYE,"§aВзять кит"),(q,r)->{take(q,t.id);menu(q);});m.open(p);}
 void take(Player p,String id){Kit t=all.get(id);if(t==null){Kythor.msg(p,"§cТакого кита нет. Список: /kits");return;}if(!can(p,t)){Kythor.msg(p,"§cДля этого кита нужна привилегия §f"+Kythor.GL.get(t.rank));Kythor.snd(p,"minecraft:entity.villager.no",.8f,1);return;}
  long w=wait(p,t);if(w>0){Kythor.msg(p,"Кит "+t.name+" §fбудет через §e"+Kythor.time(w));Kythor.snd(p,"minecraft:entity.villager.no",.8f,1);return;}
  Data d=Data.of(p);d.kd.put(id,System.currentTimeMillis()+t.cd*1000);d.dirty=true;d.save();Kythor.give(p,t.items);Kythor.msg(p,"Получен кит "+t.name);Kythor.snd(p,"minecraft:entity.player.levelup",.7f,1.3f);}}
// ================= задания Джамшута
final class Quests implements Listener{static final class Task{String type,name;Material mat;EntityType ent;int n;}
 static final class Stage{String name;int money;List<Task> tasks=new ArrayList<>();List<ItemStack> reward=new ArrayList<>();}
 List<Stage> stages=new ArrayList<>();final Kythor k;Quests(Kythor k){this.k=k;load();}
 void load(){List<Stage> o=new ArrayList<>();YamlConfiguration y=Util.yml("quests.yml");for(String id:y.getKeys(false)){ConfigurationSection s=y.getConfigurationSection(id);Stage g=new Stage();g.name=s.getString("name").replace('&','§');g.money=s.getInt("money");
   for(String r:s.getStringList("reward"))try{g.reward.add(Kythor.item(r));}catch(Exception e){k.getLogger().severe("Этап "+id+": "+e.getMessage());}
   for(String t:s.getStringList("tasks")){String[] a=t.split("\\|");Task q=new Task();q.type=a[0];q.n=Integer.parseInt(a[2]);q.name=a[3];try{if(q.type.equals("kill")){if(!a[1].equals("player"))q.mat=Material.matchMaterial(a[1]+"_spawn_egg");else q.mat=Material.PLAYER_HEAD;q.ent=EntityType.valueOf(a[1].toUpperCase(Locale.ROOT));if(q.mat==null)q.mat=Material.IRON_SWORD;}else{q.mat=Material.matchMaterial(a[1]);if(q.mat==null)throw new IllegalArgumentException(a[1]);}g.tasks.add(q);}catch(Exception e){k.getLogger().severe("Этап "+id+" задание "+t+": "+e);}}
   o.add(g);}stages=o;}
 void menu(Player p){Data d=Data.of(p);if(d.stage>=stages.size()){Kythor.msg(p,"§6Джамшут: §fВсё, начальник, работы больше нет! Ты прошёл все этапы.");return;}
  Stage g=stages.get(d.stage);Kythor.Menu m=new Kythor.Menu(5,"§8Джамшут · этап "+(d.stage+1)+" из "+stages.size()).frame(Material.ORANGE_STAINED_GLASS_PANE,Material.YELLOW_STAINED_GLASS_PANE);int done=0,sl=10;
  for(int i=0;i<g.tasks.size();i++){Task t=g.tasks.get(i);int c=Math.min(d.pr.getOrDefault(i,0),t.n);boolean ok=c>=t.n;if(ok)done++;int id=i;int b=c*20/t.n;
   m.set(sl++,ok?Kythor.icon(Material.LIME_STAINED_GLASS_PANE,"§a✔ "+t.name,"§7Выполнено"):Kythor.icon(t.mat,"§e"+t.name,"§a"+"|".repeat(b)+"§8"+"|".repeat(20-b)+" §f"+c+"§7/§f"+t.n,"",t.type.equals("give")?"§e▶ Нажми, чтобы сдать из инвентаря":t.type.equals("mine")?"§7Засчитывается, когда добываешь":"§7Засчитывается за убийства"),ok||!t.type.equals("give")?null:(q,r)->hand(q,id));if(sl==17)sl=19;}
  boolean all=done==g.tasks.size();List<String> l=new ArrayList<>(List.of("§7Готово: §f"+done+"§7 из §f"+g.tasks.size(),"","§fНаграда:","§a+ $"+g.money));for(ItemStack s:g.reward)l.add("§b+ "+(s.getItemMeta().hasDisplayName()?s.getItemMeta().getDisplayName():Util.nice(s.getType()))+" §7x"+s.getAmount());l.add("");l.add(all?"§a▶ Нажми, чтобы забрать!":"§cСначала выполни все задания");
  m.set(31,Kythor.icon(all?Material.ENDER_CHEST:Material.CHEST,g.name,l.toArray(new String[0])),all?(q,r)->claim(q):null);m.set(40,Kythor.icon(Material.ARROW,"§fНазад"),(q,r)->k.mainMenu(q));m.open(p);}
 void hand(Player p,int i){Data d=Data.of(p);if(d.stage>=stages.size())return;Stage g=stages.get(d.stage);if(i>=g.tasks.size())return;Task t=g.tasks.get(i);int need=t.n-d.pr.getOrDefault(i,0),got=0;PlayerInventory v=p.getInventory();
  for(int s=0;s<36&&got<need;s++){ItemStack it=v.getItem(s);if(it==null||it.getType()!=t.mat||it.hasItemMeta()&&(it.getItemMeta().hasDisplayName()||it.getItemMeta().hasEnchants()))continue;int q=Math.min(it.getAmount(),need-got);got+=q;if(q==it.getAmount())v.setItem(s,null);else it.setAmount(it.getAmount()-q);}
  if(got==0){Kythor.msg(p,"§6Джамшут: §fНету у тебя этого, начальник.");Kythor.snd(p,"minecraft:entity.villager.no",.8f,1);return;}add(p,i,got);Kythor.snd(p,"minecraft:entity.villager.yes",.8f,1.1f);menu(p);}
 void add(Player p,int i,int n){Data d=Data.of(p);Task t=stages.get(d.stage).tasks.get(i);int c=d.pr.getOrDefault(i,0);if(c>=t.n)return;c=Math.min(t.n,c+n);d.pr.put(i,c);d.dirty=true;if(c>=t.n){Kythor.msg(p,"§6Джамшут: §fЗадание готово: §a"+t.name);Kythor.snd(p,"minecraft:entity.experience_orb.pickup",1,1.2f);}}
 void claim(Player p){Data d=Data.of(p);if(d.stage>=stages.size())return;Stage g=stages.get(d.stage);for(int i=0;i<g.tasks.size();i++)if(d.pr.getOrDefault(i,0)<g.tasks.get(i).n)return;d.stage++;d.pr.clear();d.dirty=true;d.save();Kythor.give(p,g.reward);Kythor.money(p,g.money);p.closeInventory();p.sendTitle("§6Этап пройден!",g.name,10,60,20);Kythor.snd(p,"minecraft:ui.toast.challenge_complete",.8f,1);Bukkit.broadcastMessage(Kythor.P+"§e"+p.getName()+" §fпрошёл "+g.name+" §fу Джамшута!");}
 void event(Player p,String ty,Object o){Data d=Data.of(p);if(d.stage>=stages.size())return;List<Task> l=stages.get(d.stage).tasks;for(int i=0;i<l.size();i++){Task t=l.get(i);if(t.type.equals(ty)&&(ty.equals("kill")?t.ent==o:t.mat==o))add(p,i,1);}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void brk(BlockBreakEvent e){if(e.getPlayer().getGameMode()==GameMode.SURVIVAL)event(e.getPlayer(),"mine",e.getBlock().getType());}
 @EventHandler public void death(EntityDeathEvent e){Player q=e.getEntity().getKiller();if(q!=null&&q!=e.getEntity())event(q,"kill",e.getEntity().getType());}}
// ================= автошахта
final class Mine implements Listener{static final int X0=288,X1=312,Z0=-12,Z1=12,Y0=187,Y1=199;
 static final class T{String name;int w;BarColor c;Material[] m;double[] p;T(String n,int w,BarColor c,Object... a){name=n;this.w=w;this.c=c;m=new Material[a.length/2];p=new double[m.length];double s=0;for(int i=0;i<m.length;i++){m[i]=(Material)a[i*2];s+=((Number)a[i*2+1]).doubleValue();p[i]=s;}}
  Material roll(){double r=Kythor.R.nextDouble()*p[p.length-1];for(int i=0;i<p.length;i++)if(r<p[i])return m[i];return m[0];}}
 static final T[] A={
  new T("§fОбычная",50,BarColor.WHITE,Material.STONE,52,Material.COAL_ORE,14,Material.IRON_ORE,12,Material.COPPER_ORE,7,Material.GOLD_ORE,5,Material.REDSTONE_ORE,4,Material.LAPIS_ORE,4,Material.DIAMOND_ORE,1.5,Material.EMERALD_ORE,.4),
  new T("§9Редкая",28,BarColor.BLUE,Material.STONE,38,Material.COAL_ORE,12,Material.IRON_ORE,16,Material.GOLD_ORE,11,Material.REDSTONE_ORE,7,Material.LAPIS_ORE,8,Material.DIAMOND_ORE,4,Material.EMERALD_ORE,2,Material.IRON_BLOCK,.6),
  new T("§5Эпическая",15,BarColor.PURPLE,Material.DEEPSLATE,30,Material.DEEPSLATE_IRON_ORE,17,Material.DEEPSLATE_GOLD_ORE,15,Material.DEEPSLATE_LAPIS_ORE,10,Material.DEEPSLATE_DIAMOND_ORE,9,Material.DEEPSLATE_EMERALD_ORE,6,Material.GOLD_BLOCK,1,Material.DIAMOND_BLOCK,.25,Material.ANCIENT_DEBRIS,.25),
  new T("§6§lЛегендарная",7,BarColor.YELLOW,Material.NETHERRACK,30,Material.NETHER_GOLD_ORE,15,Material.NETHER_QUARTZ_ORE,14,Material.GOLD_BLOCK,3,Material.DEEPSLATE_DIAMOND_ORE,14,Material.DEEPSLATE_EMERALD_ORE,9,Material.DIAMOND_BLOCK,1,Material.EMERALD_BLOCK,.8,Material.ANCIENT_DEBRIS,2)};
 final Kythor k;T cur=A[0];long left=300;boolean busy;final BossBar bar;
 Mine(Kythor k){this.k=k;bar=Bukkit.createBossBar("Автошахта",BarColor.BLUE,BarStyle.SEGMENTED_10);Bukkit.getScheduler().runTaskLater(k,this::reset,100);}
 boolean in(Location l){return l.getWorld()==k.spawn&&l.getX()>200;}
 boolean pit(int x,int y,int z){return x>=X0&&x<=X1&&z>=Z0&&z<=Z1&&y>=Y0&&y<=Y1;}
 void go(Player p){Runnable r=()->{p.setFallDistance(0);p.teleportAsync(new Location(k.spawn,300.5,201,20.5,180,0));Kythor.msg(p,"Автошахта: "+cur.name+"§f, обновление через §b"+Kythor.time(left)+"§f. Осторожно, здесь PvP!");};if(p.getWorld()==k.spawn)r.run();else k.warm(p,"Телепорт на шахту",r);}
 void second(){if(Bukkit.getOnlinePlayers().isEmpty())return;left--;
  for(Player p:Bukkit.getOnlinePlayers()){if(in(p.getLocation()))bar.addPlayer(p);else bar.removePlayer(p);}
  bar.setTitle("§fАвтошахта: "+cur.name+" §8• §fобновление через §b"+Kythor.time(Math.max(0,left)));bar.setColor(cur.c);bar.setProgress(Math.max(0,Math.min(1,left/300.0)));
  if(left==30||left==10)for(Player p:bar.getPlayers())Kythor.msg(p,"Шахта обновится через §b"+left+" с§f. Тебя поднимет наверх.");
  if(left<=0)reset();}
 int solid(){int n=0;for(int x=X0;x<=X1;x+=4)for(int z=Z0;z<=Z1;z+=4)for(int y=Y0;y<=Y1;y+=4)if(k.spawn.getBlockAt(x,y,z).getType()!=Material.AIR)n++;return n;}
 void reset(){if(busy)return;busy=true;left=300;int s=0;for(T t:A)s+=t.w;int r=Kythor.R.nextInt(s);for(T t:A){r-=t.w;if(r<0){cur=t;break;}}
  for(Player p:k.spawn.getPlayers()){Location l=p.getLocation();if(pit(l.getBlockX(),l.getBlockY(),l.getBlockZ())||pit(l.getBlockX(),l.getBlockY()+1,l.getBlockZ())){p.setFallDistance(0);p.teleportAsync(new Location(k.spawn,300.5,201,20.5,180,0));}}
  T t=cur;for(int y=Y0;y<=Y1;y++){int yy=y;Bukkit.getScheduler().runTaskLater(k,()->{for(int x=X0;x<=X1;x++)for(int z=Z0;z<=Z1;z++)k.spawn.getBlockAt(x,yy,z).setType(t.roll(),false);if(yy==Y1){busy=false;if(t==A[3])Bukkit.broadcastMessage(Kythor.P+"Автошахта стала "+t.name+"§f! Скорее на §b/mine");else for(Player p:bar.getPlayers())Kythor.msg(p,"Шахта обновилась: "+t.name);}},(y-Y0)*2L+1);}}
 @EventHandler(priority=EventPriority.LOWEST) public void brk(BlockBreakEvent e){Block b=e.getBlock();if(b.getWorld()==k.spawn&&e.getPlayer().getGameMode()!=GameMode.CREATIVE&&!pit(b.getX(),b.getY(),b.getZ()))e.setCancelled(true);}}
// ================= случайный телепорт
final class Rtp{final Kythor k;final ArrayDeque<Location> pool=new ArrayDeque<>();int busy;final Map<UUID,Long> kd=new HashMap<>();final Set<UUID> going=new HashSet<>();Rtp(Kythor k){this.k=k;}
 void fill(){if(pool.size()+busy<8&&busy<2)find(l->pool.add(l),0);}
 void find(Consumer<Location> ok,int tr){busy++;double a=Kythor.R.nextDouble()*Math.PI*2,d=700+Kythor.R.nextDouble()*4000;int x=(int)(Math.cos(a)*d),z=(int)(Math.sin(a)*d);x=Math.max(-4900,Math.min(4900,x));z=Math.max(-4900,Math.min(4900,z));int X=x,Z=z;
  k.main.getChunkAtAsync(x>>4,z>>4,true).thenAccept(c->{Runnable r=()->{busy--;Location l=safe(X,Z);if(l!=null)ok.accept(l);else if(tr<12)find(ok,tr+1);};if(Bukkit.isPrimaryThread())r.run();else Bukkit.getScheduler().runTask(k,r);});}
 Location safe(int x,int z){Block b=k.main.getHighestBlockAt(x,z);Material m=b.getType();if(b.getY()<50||b.isLiquid()||!m.isSolid()||m==Material.CACTUS||m==Material.MAGMA_BLOCK||m==Material.POWDER_SNOW||m.name().endsWith("LEAVES")||k.claims.at(b.getLocation())!=null)return null;if(!b.getRelative(0,1,0).isPassable()||b.getRelative(0,1,0).isLiquid()||!b.getRelative(0,2,0).isPassable())return null;return b.getLocation().add(.5,1,.5);}
 void cmd(Player p){long w=(kd.getOrDefault(p.getUniqueId(),0L)-System.currentTimeMillis()+999)/1000;if(w>0){Kythor.msg(p,"Подожди ещё §b"+w+" с§f.");return;}if(p.getWorld()==k.spawn)go(p);else k.warm(p,"Случайный телепорт",()->go(p));}
 void go(Player p){if(!going.add(p.getUniqueId()))return;Location l=pool.poll();if(l!=null){tp(p,l);return;}if(p.getWorld()==k.spawn&&p.getLocation().getY()<195)p.teleportAsync(k.spawnLoc());Kythor.msg(p,"Ищу место, секунду...");UUID u=p.getUniqueId();find(x->{if(p.isOnline())tp(p,x);else going.remove(u);},0);Bukkit.getScheduler().runTaskLater(k,()->going.remove(u),200);}
 void tp(Player p,Location l){kd.put(p.getUniqueId(),System.currentTimeMillis()+20000);p.setFallDistance(0);p.teleportAsync(l).thenAccept(o->Bukkit.getScheduler().runTask(k,()->{going.remove(p.getUniqueId());if(!p.isOnline())return;p.setFallDistance(0);p.setNoDamageTicks(100);p.sendTitle("§b§lУдачи!","§7"+l.getBlockX()+", "+l.getBlockY()+", "+l.getBlockZ(),5,35,15);Kythor.snd(p,"minecraft:entity.enderman.teleport",.7f,1.2f);}));}}
// ================= приваты
final class Claims implements Listener{static final class C{UUID owner;String name,world;int x,y,z,r,hp=5;Set<String> mem=new LinkedHashSet<>();boolean has(int a,int b,int c){return Math.abs(a-x)<=r&&Math.abs(b-y)<=r&&Math.abs(c-z)<=r;}}
 static final LinkedHashMap<Material,Integer> SZ=new LinkedHashMap<>();static{SZ.put(Material.IRON_BLOCK,5);SZ.put(Material.GOLD_BLOCK,8);SZ.put(Material.DIAMOND_BLOCK,12);SZ.put(Material.EMERALD_BLOCK,16);SZ.put(Material.NETHERITE_BLOCK,25);}
 final List<C> list=new ArrayList<>();final Kythor k;boolean dirty;final File f;
 Claims(Kythor k){this.k=k;f=new File(k.getDataFolder(),"claims.yml");YamlConfiguration y=YamlConfiguration.loadConfiguration(f);for(String id:y.getKeys(false)){ConfigurationSection s=y.getConfigurationSection(id);C c=new C();c.owner=UUID.fromString(s.getString("owner"));c.name=s.getString("name");c.world=s.getString("world");c.x=s.getInt("x");c.y=s.getInt("y");c.z=s.getInt("z");c.r=s.getInt("r");c.hp=s.getInt("hp");c.mem.addAll(s.getStringList("members"));list.add(c);}}
 void save(){if(!dirty)return;YamlConfiguration y=new YamlConfiguration();int i=0;for(C c:list){String p="c"+(i++)+".";y.set(p+"owner",c.owner.toString());y.set(p+"name",c.name);y.set(p+"world",c.world);y.set(p+"x",c.x);y.set(p+"y",c.y);y.set(p+"z",c.z);y.set(p+"r",c.r);y.set(p+"hp",c.hp);y.set(p+"members",new ArrayList<>(c.mem));}try{y.save(f);dirty=false;}catch(IOException e){k.getLogger().severe("Приваты не сохранены: "+e);}}
 C at(Location l){if(list.isEmpty())return null;String w=l.getWorld().getName();int x=l.getBlockX(),y=l.getBlockY(),z=l.getBlockZ();for(C c:list)if(c.has(x,y,z)&&c.world.equals(w))return c;return null;}
 C stone(Block b){if(!SZ.containsKey(b.getType()))return null;for(C c:list)if(c.x==b.getX()&&c.y==b.getY()&&c.z==b.getZ()&&c.world.equals(b.getWorld().getName()))return c;return null;}
 boolean isStone(Block b){return stone(b)!=null;}
 boolean ok(Player p,C c){return c==null||c.owner.equals(p.getUniqueId())||c.mem.contains(p.getName().toLowerCase(Locale.ROOT))||p.getGameMode()==GameMode.CREATIVE&&p.hasPermission("kythor.admin");}
 boolean deny(Player p,Block b){C c=at(b.getLocation());if(ok(p,c))return false;p.sendActionBar("§cПриват игрока §f"+c.name);return true;}
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void place(BlockPlaceEvent e){Player p=e.getPlayer();Block b=e.getBlock();if(deny(p,b)){e.setCancelled(true);return;}Integer r=SZ.get(b.getType());if(r==null||b.getWorld()==k.spawn||p.isSneaking())return;
  String w=b.getWorld().getName();int n=0;for(C c:list){if(c.owner.equals(p.getUniqueId()))n++;if(c.world.equals(w)&&!ok(p,c)&&Math.abs(c.x-b.getX())<=c.r+r&&Math.abs(c.y-b.getY())<=c.r+r&&Math.abs(c.z-b.getZ())<=c.r+r){e.setCancelled(true);Kythor.msg(p,"§cСлишком близко к привату игрока §f"+c.name);return;}}
  if(n>=5){e.setCancelled(true);Kythor.msg(p,"§cУ тебя уже 5 приватов. Присядь, чтобы поставить обычный блок.");return;}
  C c=new C();c.owner=p.getUniqueId();c.name=p.getName();c.world=w;c.x=b.getX();c.y=b.getY();c.z=b.getZ();c.r=r;list.add(c);dirty=true;save();Kythor.msg(p,"Приват создан: §b"+(r*2+1)+"x"+(r*2+1)+"x"+(r*2+1)+"§f. Нажми на блок ПКМ для настройки.");Kythor.snd(p,"minecraft:block.beacon.activate",.8f,1.3f);show(p,c);}
 void show(Player p,C c){int r=c.r;for(int t=0;t<6;t++)Bukkit.getScheduler().runTaskLater(k,()->{if(p.isOnline()&&p.getWorld().getName().equals(c.world))for(int i=-r;i<=r;i++)for(int s=-1;s<2;s+=2)for(int h=-1;h<3;h+=3){p.spawnParticle(Particle.HAPPY_VILLAGER,c.x+i+.5,c.y+h+.5,c.z+s*r+.5,1);p.spawnParticle(Particle.HAPPY_VILLAGER,c.x+s*r+.5,c.y+h+.5,c.z+i+.5,1);}},t*20L);}
 void remove(C c){list.remove(c);dirty=true;save();}
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void brk(BlockBreakEvent e){Player p=e.getPlayer();C s=stone(e.getBlock());if(s!=null){boolean own=s.owner.equals(p.getUniqueId())||p.getGameMode()==GameMode.CREATIVE&&p.hasPermission("kythor.admin");if(!own){e.setCancelled(true);Kythor.msg(p,"§cЭто приват игрока §f"+s.name+"§c. Его можно только взорвать.");return;}remove(s);Kythor.msg(p,"Приват снят.");return;}if(deny(p,e.getBlock()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGH) public void use(PlayerInteractEvent e){Block b=e.getClickedBlock();if(b==null||e.getAction()!=Action.RIGHT_CLICK_BLOCK)return;Player p=e.getPlayer();C s=stone(b);if(s!=null&&s.owner.equals(p.getUniqueId())&&!p.isSneaking()&&e.getHand()==EquipmentSlot.HAND){e.setCancelled(true);edit(p,s);return;}
  String n=b.getType().name();if((b.getState() instanceof Container||n.endsWith("DOOR")||n.endsWith("GATE")||n.endsWith("BUTTON")||n.equals("LEVER")||n.endsWith("ANVIL")||n.endsWith("BED"))&&deny(p,b))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void be(PlayerBucketEmptyEvent e){if(deny(e.getPlayer(),e.getBlock()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void bf(PlayerBucketFillEvent e){if(deny(e.getPlayer(),e.getBlock()))e.setCancelled(true);}
 void boom(Location o,List<Block> l){for(Block b:new ArrayList<>(l)){C c=stone(b);if(c!=null)gone(c);}for(C c:new ArrayList<>(list))if(c.r==25&&c.world.equals(o.getWorld().getName())&&Math.abs(c.x+.5-o.getX())<4&&Math.abs(c.y+.5-o.getY())<4&&Math.abs(c.z+.5-o.getZ())<4){c.hp--;dirty=true;if(c.hp<=0){o.getWorld().getBlockAt(c.x,c.y,c.z).setType(Material.AIR);gone(c);}}}
 void gone(C c){remove(c);Player p=Bukkit.getPlayer(c.owner);if(p!=null){Kythor.msg(p,"§c§lТвой приват взорвали! §f"+c.x+", "+c.y+", "+c.z);Kythor.snd(p,"minecraft:entity.wither.spawn",.5f,1.4f);}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void ex(EntityExplodeEvent e){boom(e.getLocation(),e.blockList());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void bx(BlockExplodeEvent e){boom(e.getBlock().getLocation(),e.blockList());}
 boolean pis(Block p,List<Block> l,BlockFace f){C a=at(p.getLocation());for(Block b:l){if(isStone(b))return true;C c=at(b.getLocation()),d=at(b.getRelative(f).getLocation());if(c!=null&&c!=a||d!=null&&d!=a)return true;}return false;}
 @EventHandler(ignoreCancelled=true) public void pe(BlockPistonExtendEvent e){if(pis(e.getBlock(),e.getBlocks(),e.getDirection()))e.setCancelled(true);}
 @EventHandler(ignoreCancelled=true) public void pr(BlockPistonRetractEvent e){if(pis(e.getBlock(),e.getBlocks(),e.getDirection()))e.setCancelled(true);}
 List<C> of(Player p){List<C> o=new ArrayList<>();for(C c:list)if(c.owner.equals(p.getUniqueId()))o.add(c);return o;}
 void menu(Player p){Kythor.Menu m=new Kythor.Menu(5,"§8Приваты").frame(Material.GREEN_STAINED_GLASS_PANE,Material.LIME_STAINED_GLASS_PANE);int s=11;for(Map.Entry<Material,Integer> e:SZ.entrySet()){int d=e.getValue()*2+1;m.set(s++,Kythor.icon(e.getKey(),"§a§l"+Util.nice(e.getKey()),"§7Размер: §f"+d+"x"+d+"x"+d,e.getValue()==25?"§7Выдерживает §f5 взрывов рядом":"§7Можно взорвать ТНТ","","§7Поставь блок, и земля твоя.","§7Присядь, чтобы поставить без привата."),null);}
  s=29;for(C c:of(p)){m.set(s++,Kythor.icon(Material.FILLED_MAP,"§e"+c.x+", "+c.y+", "+c.z,"§7Мир: §f"+c.world,"§7Размер: §f"+(c.r*2+1),"§7Друзей: §f"+c.mem.size(),"","§e▶ Настроить"),(q,r)->edit(q,c));}
  if(s==29)m.set(31,Kythor.icon(Material.BARRIER,"§cУ тебя пока нет приватов"),null);m.set(40,Kythor.icon(Material.ARROW,"§fНазад"),(q,r)->k.mainMenu(q));m.open(p);}
 void edit(Player p,C c){if(!list.contains(c))return;Kythor.Menu m=new Kythor.Menu(4,"§8Приват "+c.x+" "+c.y+" "+c.z).frame(Material.GREEN_STAINED_GLASS_PANE,Material.LIME_STAINED_GLASS_PANE);int s=10;for(String n:c.mem){if(s==17)s=19;if(s==26)break;m.set(s++,Kythor.icon(Material.PLAYER_HEAD,"§e"+n,"§c▶ Нажми, чтобы убрать"),(q,r)->{c.mem.remove(n);dirty=true;save();edit(q,c);});}
  if(c.mem.isEmpty())m.set(13,Kythor.icon(Material.NAME_TAG,"§fДрузей пока нет","§7Добавить: §b/privat add ник","§7(стоя в привате)"),null);m.set(30,Kythor.icon(Material.GLOWSTONE_DUST,"§bПоказать границы"),(q,r)->{q.closeInventory();show(q,c);});m.set(32,Kythor.icon(Material.ARROW,"§fНазад"),(q,r)->menu(q));m.open(p);}
 void cmd(Player p,String[] a){if(a.length==0||a[0].equals("list")){menu(p);return;}C c=at(p.getLocation());if(c==null){Kythor.msg(p,"Здесь нет привата.");return;}if(a[0].equals("info")){Kythor.msg(p,"Приват игрока §b"+c.name+"§f, размер "+(c.r*2+1));show(p,c);return;}
  if(!c.owner.equals(p.getUniqueId())){Kythor.msg(p,"§cЭто не твой приват.");return;}if(a.length<2||!a[1].matches("[A-Za-z0-9_]{3,16}")){Kythor.msg(p,"/privat add ник, /privat remove ник");return;}String n=a[1].toLowerCase(Locale.ROOT);if(a[0].equals("add")){c.mem.add(n);Kythor.msg(p,"Добавлен §b"+a[1]);}else{c.mem.remove(n);Kythor.msg(p,"Убран §b"+a[1]);}dirty=true;save();}}
final class Util{static YamlConfiguration yml(String n){File f=new File(Kythor.I.getDataFolder(),n);if(!f.exists())Kythor.I.saveResource(n,false);return YamlConfiguration.loadConfiguration(f);}
 static final Map<String,String> N=Map.ofEntries(Map.entry("IRON_BLOCK","Железный блок"),Map.entry("GOLD_BLOCK","Золотой блок"),Map.entry("DIAMOND_BLOCK","Алмазный блок"),Map.entry("EMERALD_BLOCK","Изумрудный блок"),Map.entry("NETHERITE_BLOCK","Незеритовый блок"),Map.entry("DIAMOND","Алмаз"),Map.entry("GOLDEN_APPLE","Золотое яблоко"),Map.entry("ENCHANTED_GOLDEN_APPLE","Чарованное яблоко"),Map.entry("TOTEM_OF_UNDYING","Тотем"),Map.entry("NETHERITE_INGOT","Незеритовый слиток"),Map.entry("TNT","ТНТ"),Map.entry("EXPERIENCE_BOTTLE","Пузырёк опыта"),Map.entry("ELYTRA","Элитры"),Map.entry("FIREWORK_ROCKET","Фейерверк"),Map.entry("OBSIDIAN","Обсидиан"),Map.entry("ENDER_PEARL","Эндер-жемчуг"));
 static String nice(Material m){return N.getOrDefault(m.name(),m.name().toLowerCase(Locale.ROOT).replace('_',' '));}}
// проверка, что все методы API есть на сервере
final class Check{static int run(Kythor k){int bad=0;try(BufferedReader r=new BufferedReader(new InputStreamReader(k.getResource("refs.txt"),StandardCharsets.UTF_8))){String s;while((s=r.readLine())!=null){String[] a=s.split(" ");try{Class<?> c=Class.forName(a[1]);boolean ok=false;if(a[0].equals("F")){ok=c.getField(a[2]).getType().getName().equals(a[3]);}else{if(c.isInterface()!=a[0].equals("I"))throw new Exception("класс/интерфейс");if(a[2].equals("<init>")){for(var m:c.getDeclaredConstructors())if(sig(m.getParameterTypes(),void.class).equals(a[3]))ok=true;}else for(Class<?> q=c;q!=null&&!ok;q=q.getSuperclass()){for(var m:q.getDeclaredMethods())if(m.getName().equals(a[2])&&sig(m.getParameterTypes(),m.getReturnType()).equals(a[3]))ok=true;}if(!ok&&!a[2].equals("<init>"))for(var m:c.getMethods())if(m.getName().equals(a[2])&&sig(m.getParameterTypes(),m.getReturnType()).equals(a[3]))ok=true;if(!ok)for(var m:Object.class.getMethods())if(m.getName().equals(a[2]))ok=true;}
    if(!ok)throw new Exception("нет");}catch(Throwable t){bad++;k.getLogger().severe("API "+s+" : "+t);}}}catch(IOException e){k.getLogger().severe(""+e);}return bad;}
 static String sig(Class<?>[] p,Class<?> r){StringBuilder b=new StringBuilder();for(Class<?> c:p)b.append(c.getName()).append(',');return b+">"+r.getName();}}
