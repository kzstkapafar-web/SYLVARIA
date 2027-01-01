#!/usr/bin/env python3
"""Минимальные заглушки Minecraft, на которых компилируется НАСТОЯЩИЙ код фич мода."""
import re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
out = Path(sys.argv[1])

def java(name, body):
    pkg, cls = name.rsplit(".", 1)
    p = out / name.replace(".", "/"); p.parent.mkdir(parents=True, exist_ok=True)
    p.with_suffix(".java").write_text(f"package {pkg};\nimport java.util.*;\n{body}\n")

M = "net.minecraft."
B = M + "world.level.block."
java(M+"core.BlockPos", """public class BlockPos {
  private final int x,y,z;
  public BlockPos(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
  public int getX(){return x;} public int getY(){return y;} public int getZ(){return z;}
  public BlockPos offset(int a,int b,int c){return new BlockPos(x+a,y+b,z+c);}
  public BlockPos above(){return offset(0,1,0);} public BlockPos above(int n){return offset(0,n,0);}
  public BlockPos below(){return offset(0,-1,0);}
  public BlockPos east(){return offset(1,0,0);} public BlockPos west(){return offset(-1,0,0);}
  public BlockPos south(){return offset(0,0,1);} public BlockPos north(){return offset(0,0,-1);}
  public BlockPos relative(Direction d){return relative(d,1);}
  public BlockPos relative(Direction d,int n){return offset(d.getStepX()*n,d.getStepY()*n,d.getStepZ()*n);}
  public BlockPos immutable(){return this;}
  public static BlockPos containing(double a,double b,double c){return new BlockPos((int)Math.floor(a),(int)Math.floor(b),(int)Math.floor(c));}
  public static BlockPos containing(net.minecraft.world.phys.Vec3 v){return containing(v.x,v.y,v.z);}
  public static Iterable<BlockPos> betweenClosed(BlockPos a,BlockPos b){List<BlockPos> l=new ArrayList<>();
    for(int i=a.x;i<=b.x;i++)for(int j=a.y;j<=b.y;j++)for(int k=a.z;k<=b.z;k++)l.add(new BlockPos(i,j,k));return l;}
  public boolean equals(Object o){return o instanceof BlockPos p&&p.x==x&&p.y==y&&p.z==z;}
  public int hashCode(){return (y*31+z)*31+x;}
}""")
java(M+"core.Direction", """public enum Direction {
  DOWN(0,-1,0),UP(0,1,0),NORTH(0,0,-1),SOUTH(0,0,1),WEST(-1,0,0),EAST(1,0,0);
  private final int x,y,z; Direction(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
  public int getStepX(){return x;} public int getStepY(){return y;} public int getStepZ(){return z;}
  public enum Axis{X,Y,Z}
  public Axis getAxis(){return x!=0?Axis.X:y!=0?Axis.Y:Axis.Z;}
  public Direction getOpposite(){return values()[ordinal()^1];}
  public enum Plane implements Iterable<Direction>{HORIZONTAL;
    public Iterator<Direction> iterator(){return List.of(NORTH,SOUTH,WEST,EAST).iterator();}
    public Direction getRandomDirection(net.minecraft.util.RandomSource r){return values()[0]==null?null:Direction.values()[2+r.nextInt(4)];}}
  public String toString(){return name().toLowerCase();}
}""")
java(M+"world.phys.Vec3", """public class Vec3 {
  public final double x,y,z; public static final Vec3 ZERO=new Vec3(0,0,0);
  public Vec3(double x,double y,double z){this.x=x;this.y=y;this.z=z;}
  public static Vec3 atCenterOf(net.minecraft.core.BlockPos p){return new Vec3(p.getX()+.5,p.getY()+.5,p.getZ()+.5);}
  public Vec3 add(double a,double b,double c){return new Vec3(x+a,y+b,z+c);}
  public Vec3 add(Vec3 o){return add(o.x,o.y,o.z);} public Vec3 subtract(Vec3 o){return add(-o.x,-o.y,-o.z);}
  public Vec3 scale(double s){return new Vec3(x*s,y*s,z*s);}
  public Vec3 lerp(Vec3 b,double t){return add(b.subtract(this).scale(t));}
  public double distanceTo(Vec3 o){Vec3 d=subtract(o);return Math.sqrt(d.x*d.x+d.y*d.y+d.z*d.z);}
}""")
java(M+"util.RandomSource", """public interface RandomSource {
  int nextInt(int n); double nextDouble(); float nextFloat(); boolean nextBoolean();
  static RandomSource create(long s){Random r=new Random(s); return new RandomSource(){
    public int nextInt(int n){return r.nextInt(n);} public double nextDouble(){return r.nextDouble();}
    public float nextFloat(){return r.nextFloat();} public boolean nextBoolean(){return r.nextBoolean();}};}
}""")
java(M+"tags.BlockTags", """public class BlockTags { public static final String DIRT="dirt",LOGS="logs",LEAVES="leaves",BASE_STONE_OVERWORLD="base_stone_overworld"; }""")
java(B+"state.properties.Property", "public class Property<T> { public final String name; public Property(String n){name=n;} }")
java(B+"state.properties.DoubleBlockHalf", "public enum DoubleBlockHalf { UPPER,LOWER; public String toString(){return name().toLowerCase();} }")
java(B+"state.BlockState", """import net.minecraft.world.level.block.*; import net.minecraft.world.level.block.state.properties.Property;
public class BlockState {
  public final Block block; public final Map<String,Object> values;
  public BlockState(Block b,Map<String,Object> v){block=b;values=v;}
  public <T> BlockState setValue(Property<T> p,T v){Map<String,Object> m=new TreeMap<>(values);m.put(p.name,v);return new BlockState(block,m);}
  @SuppressWarnings("unchecked") public <T> T getValue(Property<T> p){return (T)values.get(p.name);}
  public boolean is(Block b){return block==b;} public boolean is(String tag){return block.tags.contains(tag);}
  public Block getBlock(){return block;} public boolean isAir(){return block==Blocks.AIR;}
  public boolean canBeReplaced(){return isAir()||block.name.equals("water");}
  public boolean isSolid(){return block.solid;}
  public Fluid getFluidState(){return new Fluid(block.name.equals("water"));}
  public boolean canSurvive(net.minecraft.world.level.WorldGenLevel l,net.minecraft.core.BlockPos p){return block.survives(l,p);}
  public record Fluid(boolean water){public boolean isEmpty(){return !water;}}
}""")
java(B+"Block", """import net.minecraft.world.level.block.state.BlockState;
public class Block {
  public final String name; public final Set<String> tags=new HashSet<>(); public boolean solid=true;
  public Block(String n){name=n;}
  public BlockState defaultBlockState(){Map<String,Object> m=new TreeMap<>();
    if(name.endsWith("branch"))for(String d:new String[]{"down","up","north","south","west","east"})m.put(d,false);
    if(name.endsWith("spike"))m.put("size",0); if(name.endsWith("strand"))m.put("tip",true);
    if(name.endsWith("log")||name.endsWith("wood")||name.endsWith("pillar"))m.put("axis","y");
    if(name.endsWith("reeds")||name.endsWith("tall_bloom"))m.put("half","lower");
    if(name.equals("orange_leaves"))m.put("fruit",0);
    if(name.endsWith("bars"))for(String d:new String[]{"north","south","west","east"})m.put(d,false);
    if(name.endsWith("chain"))m.put("axis","y"); if(name.endsWith("seal"))m.put("active",false);
    if(name.endsWith("slab"))m.put("type","bottom");
    return new BlockState(this,m);}
  /** Повторяет правила выживания настоящих блоков мода. */
  public boolean survives(net.minecraft.world.level.WorldGenLevel l,net.minecraft.core.BlockPos p){
    BlockState b=l.getBlockState(p.below());
    if(name.equals("lily"))return b.block.name.equals("water");
    if(name.equals("reeds")||name.equals("tall_bloom")||name.equals("dead_bush"))return b.is("dirt");
    if(name.endsWith("carpet")||name.equals("leaf_litter"))return !b.isAir();
    return b.is("dirt")||b.is("logs")||b.is("base_stone_overworld")||b.block.name.equals("crystal_block");}
}""")
java(B+"BushBlock", "public class BushBlock extends Block { public BushBlock(String n){super(n);} }")
java(B+"SlabBlock", "public class SlabBlock extends Block { public SlabBlock(String n){super(n);} }")
P = M + "world.level.block.state.properties.Property"
java(B+"RotatedPillarBlock", f"public class RotatedPillarBlock {{ public static final {P}<net.minecraft.core.Direction.Axis> AXIS=new {P}<>(\"axis\"); }}")
java(B+"LeavesBlock", f"public class LeavesBlock {{ public static final {P}<Integer> DISTANCE=new {P}<>(\"distance\"); }}")
java(B+"ChestBlock", f"public class ChestBlock {{ public static final {P}<net.minecraft.core.Direction> FACING=new {P}<>(\"facing\"); }}")
java(B+"DoublePlantBlock", f"public class DoublePlantBlock {{ public static final {P}<net.minecraft.world.level.block.state.properties.DoubleBlockHalf> HALF=new {P}<>(\"half\"); }}")
java(B+"PipeBlock", f"""public class PipeBlock {{ public static final Map<net.minecraft.core.Direction,{P}<Boolean>> PROPERTY_BY_DIRECTION=new HashMap<>();
  static{{for(net.minecraft.core.Direction d:net.minecraft.core.Direction.values())PROPERTY_BY_DIRECTION.put(d,new {P}<>(d.toString()));}} }}""")
java("net.sylvariamod.block.SylvariaStrandBlock", f"public class SylvariaStrandBlock {{ public static final {P}<Boolean> TIP=new {P}<>(\"tip\"); }}")
java("net.sylvariamod.block.SylvariaSpikeBlock", f"public class SylvariaSpikeBlock {{ public static final {P}<Integer> SIZE=new {P}<>(\"size\"); }}")

java("net.sylvariamod.block.OrangeLeavesBlock", f"public class OrangeLeavesBlock {{ public static final {P}<Integer> FRUIT=new {P}<>(\"fruit\"); }}")

java("net.sylvariamod.block.SylvariaPortalBlock", f"public class SylvariaPortalBlock {{ public static final {P}<net.minecraft.core.Direction.Axis> AXIS=new {P}<>(\"axis\"); }}")

# ModBlocks: поля берутся из настоящего файла, свойства (теги, твёрдость) из тегов мода
src = (ROOT / "src/main/java/net/sylvariamod/block/ModBlocks.java").read_text()
fields = re.findall(r'RegistryObject<Block> (\w+)\s*=\s*([\w.]+)\(\s*"(\w+)"', src)
import json
tags = {}
for t in ("dirt", "logs", "leaves", "base_stone_overworld"):
    for v in json.loads((ROOT / f"src/main/resources/data/minecraft/tags/block/{t}.json").read_text())["values"]:
        tags.setdefault(v.split(":")[1], []).append(t)
decl = []
for field, kind, name in fields:
    short = name.replace("sylvaria_", "", 1)
    flora = kind in ("plant", "tall") or short in ("lily", "sapling")     # как в игре: только наследники BushBlock
    cls = "net.minecraft.world.level.block.SlabBlock" if short.endswith("slab") else \
          "net.minecraft.world.level.block.BushBlock" if flora else "Block"
    init = "".join(f'b.tags.add("{t}");' for t in tags.get(name, []))
    decl.append(f'public static final Reg {field}=new Reg(make(new {cls}("{short}"),{str(not flora).lower()},"{",".join(tags.get(name, []))}"));')
java("net.sylvariamod.block.ModBlocks", """import net.minecraft.world.level.block.Block;
public class ModBlocks {
  public record Reg(Block b){public Block get(){return b;}}
  static Block make(Block b,boolean solid,String tags){b.solid=solid;for(String t:tags.split(","))if(!t.isEmpty())b.tags.add(t);return b;}
""" + "\n".join(decl) + "\n}")

vanilla = ["AIR", "DEAD_BUSH", "PODZOL", "MYCELIUM", "MOSS_BLOCK", "GRASS_BLOCK", "CHEST", "BEDROCK", "WATER", "GRAVEL", "STONE", "COBWEB", "BONE_BLOCK"]
java(B+"Blocks", "public class Blocks {\n" + "\n".join(
    f'public static final Block {v}=new Block("{v.lower()}");' for v in vanilla) +
    "\nstatic{AIR.solid=false;WATER.solid=false;DEAD_BUSH.solid=false;}}")

L = M + "world.level."
java(L+"WorldGenLevel", """import net.minecraft.core.BlockPos; import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
public interface WorldGenLevel {
  BlockState getBlockState(BlockPos p); boolean setBlock(BlockPos p,BlockState s,int flags); boolean ensureCanWrite(BlockPos p);
  int getHeight(Heightmap.Types t,int x,int z); long getSeed();
  default BlockState.Fluid getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
}""")
java(L+"levelgen.Heightmap", "public class Heightmap { public enum Types{WORLD_SURFACE_WG,OCEAN_FLOOR_WG,OCEAN_FLOOR,MOTION_BLOCKING,MOTION_BLOCKING_NO_LEAVES} }")
java("com.mojang.serialization.Codec", "public class Codec<T> {}")
F = L + "levelgen.feature."
java(F+"configurations.NoneFeatureConfiguration", "public class NoneFeatureConfiguration { public static final com.mojang.serialization.Codec<NoneFeatureConfiguration> CODEC=new com.mojang.serialization.Codec<>(); }")
java(F+"FeaturePlaceContext", """public record FeaturePlaceContext<C>(net.minecraft.world.level.WorldGenLevel level,net.minecraft.util.RandomSource random,net.minecraft.core.BlockPos origin){}""")
java(F+"Feature", "public abstract class Feature<C> { public Feature(com.mojang.serialization.Codec<C> c){} public abstract boolean place(FeaturePlaceContext<C> c); }")
java(M+"world.RandomizableContainer", "public class RandomizableContainer { public static void setBlockEntityLootTable(Object a,Object b,Object c,Object d){} }")
java(M+"resources.ResourceKey", "public class ResourceKey<T> { public static <T> ResourceKey<T> create(Object r,Object l){return new ResourceKey<>();} }")
java(M+"resources.ResourceLocation", "public class ResourceLocation { public static ResourceLocation fromNamespaceAndPath(String a,String b){return new ResourceLocation();} }")
java(M+"core.registries.Registries", "public class Registries { public static final Object LOOT_TABLE=null; }")
java(M+"world.level.storage.loot.LootTable", "public class LootTable {}")
java("net.sylvariamod.SylvariaMod", 'public class SylvariaMod { public static final String MODID="sylvaria"; }')
