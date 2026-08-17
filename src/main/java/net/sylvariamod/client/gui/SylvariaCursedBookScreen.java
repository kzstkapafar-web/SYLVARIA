package net.sylvariamod.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.sylvariamod.SylvariaMod;

import java.util.ArrayList;
import java.util.List;

/**
 * GUI проклятой книги храма - по запросу пользователя (файл "храм.txt"): собственный
 * интерфейс с несколькими страницами лора (история алтаря, храма, осколка, последствия,
 * загадки, финал). НЕ переиспользует ванильный BookViewScreen - свой фон, своя навигация,
 * своя типографика, чтобы визуально не выглядеть как обычная книга Minecraft.
 */
public class SylvariaCursedBookScreen extends Screen {

    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/cursed_book_background.png");

    private static final int TEX_WIDTH = 192;
    private static final int TEX_HEIGHT = 192;

    /**
     * Лор храма - 7 страниц, как запрошено: история алтаря, история храма, история осколка,
     * причина, по которой его спрятали, последствия использования, загадки об алтаре,
     * финальная связка всех элементов воедино. Текст написан самостоятельно, атмосферно,
     * в теме "древний проклятый храм".
     */
    private static final String[] PAGE_KEYS = {
            "page1", "page2", "page3", "page4", "page5", "page6", "page7"
    };

    private int currentPage = 0;
    private Button prevButton;
    private Button nextButton;
    private List<FormattedCharSequence> wrappedLines = List.of();

    public SylvariaCursedBookScreen() {
        super(Component.translatable("gui.sylvaria.cursed_book.title"));
    }

    @Override
    protected void init() {
        int x = (this.width - TEX_WIDTH) / 2;
        int y = (this.height - TEX_HEIGHT) / 2;

        this.prevButton = Button.builder(Component.literal("<"), b -> turnPage(-1))
                .bounds(x + 20, y + TEX_HEIGHT - 24, 20, 20)
                .build();
        this.nextButton = Button.builder(Component.literal(">"), b -> turnPage(1))
                .bounds(x + TEX_WIDTH - 40, y + TEX_HEIGHT - 24, 20, 20)
                .build();

        this.addRenderableWidget(this.prevButton);
        this.addRenderableWidget(this.nextButton);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(x + TEX_WIDTH / 2 - 40, y + TEX_HEIGHT + 6, 80, 20)
                .build());

        rewrapCurrentPage();
        updateButtons();
    }

    private void turnPage(int delta) {
        int next = currentPage + delta;
        if (next < 0 || next >= PAGE_KEYS.length) return;
        currentPage = next;
        rewrapCurrentPage();
        updateButtons();
    }

    private void updateButtons() {
        this.prevButton.active = currentPage > 0;
        this.nextButton.active = currentPage < PAGE_KEYS.length - 1;
    }

    private void rewrapCurrentPage() {
        Component pageText = Component.translatable("gui.sylvaria.cursed_book." + PAGE_KEYS[currentPage]);
        int textWidth = TEX_WIDTH - 40;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (FormattedText line : this.font.getSplitter().splitLines(pageText, textWidth, net.minecraft.network.chat.Style.EMPTY)) {
            lines.add(Language.getInstance().getVisualOrder(line));
        }
        this.wrappedLines = lines;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        int x = (this.width - TEX_WIDTH) / 2;
        int y = (this.height - TEX_HEIGHT) / 2;

        RenderSystem.enableBlend();
        graphics.blit(BACKGROUND, x, y, 0, 0, TEX_WIDTH, TEX_HEIGHT, TEX_WIDTH, TEX_HEIGHT);
        RenderSystem.disableBlend();

        // Заголовок страницы - тускло-красный, в теме проклятой книги (не чёрный ванильный).
        Component header = Component.translatable("gui.sylvaria.cursed_book.header",
                currentPage + 1, PAGE_KEYS.length);
        graphics.drawCenteredString(this.font, header, this.width / 2, y + 14, 0xB03030);

        int textY = y + 32;
        for (FormattedCharSequence line : wrappedLines) {
            graphics.drawString(this.font, line, x + 20, textY, 0xD8C8C8, false);
            textY += this.font.lineHeight + 2;
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
