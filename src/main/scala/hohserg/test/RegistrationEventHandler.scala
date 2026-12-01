package hohserg.test

import net.minecraft.block.Block
import net.minecraft.item.crafting.IRecipe
import net.minecraft.item.{Item, ItemBlock}
import net.minecraft.potion.Potion
import net.minecraftforge.event.RegistryEvent.Register
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent
import net.minecraftforge.registries.IForgeRegistryEntry

import scala.collection.JavaConverters.iterableAsScalaIterableConverter
import scala.reflect.ClassTag

class RegistrationEventHandler(preInit: FMLPreInitializationEvent) {

  val supportedTypes = Set[Class[_ <: IForgeRegistryEntry[_]]](
    classOf[Item],
    classOf[Block],
    classOf[Potion],
    classOf[IRecipe]
  )

  val allMarked: Map[Class[_ <: IForgeRegistryEntry[_]], Seq[_ <: IForgeRegistryEntry[_]]] = {
    for {
      elem <- preInit.getAsmData.getAll(classOf[Registrable].getName).asScala
      className = elem.getClassName + (if (elem.getClassName.endsWith("$")) "" else "$")
      cl = Class.forName(className)
      v = cl.getDeclaredField("MODULE$").get(null).asInstanceOf[IForgeRegistryEntry[_]]
    } yield v
  }.toSeq.groupBy(v => supportedTypes.filter(_.isAssignableFrom(v.getClass)).head)

  def getCasted[E <: IForgeRegistryEntry[E] : ClassTag]: Seq[E] = allMarked.getOrElse(implicitly[ClassTag[E]].runtimeClass.asInstanceOf[Class[E]], Seq()).asInstanceOf[Seq[E]]

  val blocks: Seq[Block] = getCasted[Block]
  val items: Seq[Item] = getCasted[Item]
  val potions: Seq[Potion] = getCasted[Potion]
  val recipes: Seq[IRecipe] = getCasted[IRecipe] //нужна ленивация инициализация, но похоже нельзя отличить класс, не загружая его, токо если через asm

  private def nameByClass(item: Any): String = item.getClass.getSimpleName.dropRight(1).flatMap((i: Char) => if (i.isUpper) "_" + i.toLower else "" + i).drop(1)

  type PostRegister[A <: IForgeRegistryEntry[A]] = A => Unit
  implicit val block: PostRegister[Block] = i => i.setTranslationKey(i.getRegistryName.getPath)
  implicit val item: PostRegister[Item] = i => i.setTranslationKey(i.getRegistryName.getPath)
  implicit val potion: PostRegister[Potion] = i => i.setPotionName("potion." + i.getRegistryName.getPath + ".name")
  implicit val recipe: PostRegister[IRecipe] = _ => ()

  def register[A <: IForgeRegistryEntry[A] : PostRegister](e: Register[A], v: A): Unit = {
    if (v.getRegistryName == null)
      throw new IllegalArgumentException("object marked by @Registrable should extends BaseRegistrable or set registry name: " + v)
    e.getRegistry.register(v)
    implicitly[PostRegister[A]].apply(v)
  }

  @SubscribeEvent
  def registerBlocks(e: Register[Block]): Unit = {
    blocks.foreach(register(e, _))
  }

  @SubscribeEvent
  def registerItems(e: Register[Item]): Unit = {
    items.foreach(register(e, _))
    blocks
      .map(b => new ItemBlock(b).setRegistryName(b.getRegistryName))
      .foreach(register(e, _))
  }

  @SubscribeEvent
  def registerPotions(e: Register[Potion]): Unit = {
    potions.foreach(register(e, _))
  }

  @SubscribeEvent
  def registerRecipes(e: Register[IRecipe]): Unit = {
    recipes.foreach(register(e, _))
  }
}
