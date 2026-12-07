package com.riseofdragons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Sag tiklayinca gorev kitabini acan esya. */
public class QuestBookItem extends Item {
    public QuestBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).withStyle(style -> style.withColor(0xFFC83C));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            RiseOfDragons.openBook.run();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Sağ tıkla: kitabı aç").withStyle(ChatFormatting.GRAY));
        int done = 0;
        for (QuestBook.Quest q : QuestBook.quests) {
            if (ClientState.done(q.id)) {
                done++;
            }
        }
        lines.add(Component.literal("Tamamlanan: " + done + " / " + QuestBook.quests.size())
                .withStyle(style -> style.withColor(0x80F03C)));
    }
}
