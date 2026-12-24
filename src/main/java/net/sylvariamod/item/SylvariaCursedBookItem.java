package net.sylvariamod.item;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;

/**
 * Проклятая книга храма - по запросу пользователя (файл "храм.txt"): чёрная обложка,
 * тёмно-красные элементы, большая руна (см. текстуру item/sylvaria_cursed_book.png).
 * При использовании открывает собственный GUI (SylvariaCursedBookScreen) с лором о храме,
 * алтаре и Осколке Проклятого Алтаря - НЕ ванильную книгу писателя/письма, полностью свой
 * экран, свой фон, своя навигация по страницам.
 */
public class SylvariaCursedBookItem extends Item {

    public SylvariaCursedBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> SylvariaCursedBookItem::openScreen);
        }
        return InteractionResultHolder.success(stack);
    }

    @OnlyIn(Dist.CLIENT)
    private static void openScreen() {
        Minecraft.getInstance().setScreen(new net.sylvariamod.client.gui.SylvariaCursedBookScreen());
    }
}
