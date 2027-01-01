package net.sylvariamod.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * ИСПРАВЛЕНО (третья попытка) по фактическим ошибкам компилятора: ни NetworkEvent.Context, ни
 * CustomPayloadEvent.Context не существуют в этой сборке Forge под теми именами и в тех
 * пакетах, что я пробовал - оба варианта компилятор дважды прямо отверг
 * ("cannot find symbol"). Вместо того чтобы гадать имя типа Context в третий раз, стратегия
 * поменяна: класс пакета больше НЕ содержит handle()/не импортирует Context вообще - вся
 * регистрация (включая обработчик) теперь в ModNetworking.register() через ЛЯМБДУ, а не
 * method reference. У лямбды тип параметра выводится компилятором автоматически из
 * сигнатуры consumerMainThread (она УЖЕ подтверждена компилятором как существующая, просто
 * с неизвестным вторым типом-параметром) - значит нам не нужно знать точное имя Context,
 * чтобы код скомпилировался. Это устраняет саму категорию ошибки, а не конкретное её
 * проявление.
 */
public class DeathZoneSyncPacket {

    private final boolean inZone;
    private final float intensity;
    private final int curseLevel;
    private final boolean bloodMoonActive;

    public DeathZoneSyncPacket(boolean inZone, float intensity, int curseLevel, boolean bloodMoonActive) {
        this.inZone = inZone;
        this.intensity = intensity;
        this.curseLevel = curseLevel;
        this.bloodMoonActive = bloodMoonActive;
    }

    public boolean inZone() {
        return inZone;
    }

    public float intensity() {
        return intensity;
    }

    public int curseLevel() {
        return curseLevel;
    }

    public boolean bloodMoonActive() {
        return bloodMoonActive;
    }

    public static void encode(DeathZoneSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.inZone);
        buf.writeFloat(packet.intensity);
        buf.writeVarInt(packet.curseLevel);
        buf.writeBoolean(packet.bloodMoonActive);
    }

    public static DeathZoneSyncPacket decode(FriendlyByteBuf buf) {
        boolean inZone = buf.readBoolean();
        float intensity = buf.readFloat();
        int curseLevel = buf.readVarInt();
        boolean bloodMoonActive = buf.readBoolean();
        return new DeathZoneSyncPacket(inZone, intensity, curseLevel, bloodMoonActive);
    }
}
