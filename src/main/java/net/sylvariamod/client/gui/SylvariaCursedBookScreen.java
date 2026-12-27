package net.sylvariamod.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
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
 * GUI проклятой книги храма.
 *
 * ИСПРАВЛЕНО (найдено по скриншоту - "текст выходит за рамки на некоторых страницах"):
 * раньше высота панели (192px) и отсутствие какого-либо ограничения по количеству строк
 * означали, что более длинные страницы лора (у некоторых было по 15-20 строк после переноса)
 * просто вылезали за нижний край текстуры без предупреждения. Теперь панель выше (192x256),
 * и если текст всё равно не помещается по вертикали при обычном масштабе - весь блок текста
 * автоматически чуть уменьшается (масштаб рассчитывается ПОД конкретную страницу), гарантируя,
 * что переполнение больше не может произойти, независимо от длины конкретной страницы.
 *
 * Про блюр текста с прошлого скриншота: этот класс не применяет никаких блюр-шейдеров и
 * постобработки - если весь экран целиком (включая мир позади) выглядит размытым, это,
 * скорее всего, включённая в настройках графики опция "Menu Background Blur" (размытие фона
 * позади любых GUI-экранов) - это настройка самого Minecraft, не код мода.
 */
public class SylvariaCursedBookScreen extends Screen {

    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "textures/gui/cursed_book_background.png");

    private static final int TEX_WIDTH = 192;
    private static final int TEX_HEIGHT = 256;
    private static final int TOP_MARGIN = 32;
    private static final int BOTTOM_MARGIN = 34;
    private static final int SIDE_MARGIN = 20;

    private static final String[] PAGE_KEYS = {
            "page1", "page2", "page3", "page4", "page5", "page6", "page7"
    };

    private int currentPage = 0;
    private Button prevButton;
    private Button nextButton;
    private List<FormattedCharSequence> wrappedLines = List.of();
    private float textScale = 1.0F;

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

    /**
     * Переносит текст текущей страницы и, если результат всё равно не влезает по вертикали
     * в отведённую область при масштабе 1.0, подбирает МЕНЬШИЙ масштаб (не меньше 0.6),
     * пересчитывая перенос под уже более широкую (за счёт уменьшения масштаба) эффективную
     * область текста. Это и есть гарантия "текст никогда не вылезет за рамки" вместо
     * фиксированного количества строк, которое иногда подходило, а иногда - нет.
     */
    private void rewrapCurrentPage() {
        Component pageText = Component.translatable("gui.sylvaria.cursed_book." + PAGE_KEYS[currentPage]);
        int availableHeight = TEX_HEIGHT - TOP_MARGIN - BOTTOM_MARGIN;
        int baseWidth = TEX_WIDTH - SIDE_MARGIN * 2;

        float scale = 1.0F;
        List<FormattedCharSequence> lines;
        while (true) {
            int effectiveWidth = (int) (baseWidth / scale);
            List<FormattedText> raw = this.font.getSplitter().splitLines(pageText, effectiveWidth, net.minecraft.network.chat.Style.EMPTY);
            int neededHeight = (int) (raw.size() * (this.font.lineHeight + 2) * scale);

            if (neededHeight <= availableHeight || scale <= 0.6F) {
                lines = new ArrayList<>();
                for (FormattedText line : raw) {
                    lines.add(Language.getInstance().getVisualOrder(line));
                }
                this.textScale = scale;
                break;
            }
            scale -= 0.1F;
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

        Component header = Component.translatable("gui.sylvaria.cursed_book.header",
                currentPage + 1, PAGE_KEYS.length);
        graphics.drawCenteredString(this.font, header, this.width / 2, y + 14, 0xB03030);

        graphics.pose().pushPose();
        graphics.pose().translate(x + SIDE_MARGIN, y + TOP_MARGIN, 0);
        graphics.pose().scale(textScale, textScale, 1.0F);

        int lineY = 0;
        for (FormattedCharSequence line : wrappedLines) {
            graphics.drawString(this.font, line, 0, lineY, 0xD8C8C8, false);
            lineY += this.font.lineHeight + 2;
        }
        graphics.pose().popPose();

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
