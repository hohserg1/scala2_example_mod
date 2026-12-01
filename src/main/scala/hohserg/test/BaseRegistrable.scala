package hohserg.test

import net.minecraft.util.ResourceLocation
import net.minecraftforge.registries.IForgeRegistryEntry

trait BaseRegistrable {
  this: IForgeRegistryEntry.Impl[_] =>
  setRegistryName(new ResourceLocation(Main.modid, registryNameFactory))

  protected final def nameByClass: String = this.getClass.getSimpleName.dropRight(1).flatMap((i: Char) => if (i.isUpper) "_" + i.toLower else "" + i).drop(1)

  protected def registryNameFactory: String = nameByClass


}
