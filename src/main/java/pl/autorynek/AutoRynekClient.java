package pl.autorynek;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class AutoRynekClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config cfg = Config.load();
        Bot bot = new Bot(cfg);

        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "AutoRynek: włącz/wyłącz", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, "AutoRynek"));

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (toggle.wasPressed()) bot.setEnabled(c, !bot.enabled);
            bot.tick(c);
        });

        // F8 w otwartym GUI = zrzut slotów (do konfiguracji)
        ScreenEvents.AFTER_INIT.register((c, screen, w, h) -> {
            if (screen instanceof HandledScreen<?>) {
                ScreenKeyboardEvents.afterKeyPress(screen).register((s, key, scan, mods) -> {
                    if (key == GLFW.GLFW_KEY_F8) bot.dump(c);
                });
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((d, reg) -> d.register(literal("ar")
                .then(literal("start").executes(c -> { bot.setEnabled(mc, true); return 1; }))
                .then(literal("stop").executes(c -> { bot.setEnabled(mc, false); return 1; }))
                .then(literal("list").executes(c -> {
                    if (cfg.rules.isEmpty()) c.getSource().sendFeedback(Text.literal("Brak reguł. Użyj /ar add <maxKupno> <sprzedaż> z itemem w ręce."));
                    for (Config.Rule r : cfg.rules)
                        c.getSource().sendFeedback(Text.literal(r.item + "  kup ≤ " + Bot.fmt(r.maxBuy) + "  sprzedaj za " + Bot.fmt(r.sell) + " (za szt.)"));
                    return 1;
                }))
                .then(literal("remove").executes(c -> {
                    ItemStack st = c.getSource().getPlayer().getMainHandStack();
                    boolean ok = cfg.rules.removeIf(r -> r.item.equals(Bot.id(st)));
                    cfg.save();
                    c.getSource().sendFeedback(Text.literal(ok ? "Usunięto." : "Nie ma takiej reguły."));
                    return 1;
                }))
                .then(literal("add")
                        .then(argument("maxBuy", DoubleArgumentType.doubleArg(0))
                                .then(argument("sell", DoubleArgumentType.doubleArg(0)).executes(c -> {
                                    ItemStack st = c.getSource().getPlayer().getMainHandStack();
                                    if (st.isEmpty()) { c.getSource().sendFeedback(Text.literal("Weź item do ręki.")); return 0; }
                                    double buy = DoubleArgumentType.getDouble(c, "maxBuy");
                                    double sell = DoubleArgumentType.getDouble(c, "sell");
                                    cfg.rules.removeIf(r -> r.item.equals(Bot.id(st)));
                                    Config.Rule r = new Config.Rule();
                                    r.item = Bot.id(st); r.maxBuy = buy; r.sell = sell;
                                    cfg.rules.add(r); cfg.save();
                                    String warn = sell * (1 - cfg.marketFee) <= buy ? " (UWAGA: brak zysku po prowizji)" : "";
                                    c.getSource().sendFeedback(Text.literal("Dodano " + r.item + ": kup ≤ " + Bot.fmt(buy) + ", sprzedaj za " + Bot.fmt(sell) + warn));
                                    return 1;
                                }))))
                .then(literal("set")
                        .then(argument("key", StringArgumentType.word())
                                .then(argument("value", StringArgumentType.greedyString()).executes(c -> {
                                    c.getSource().sendFeedback(Text.literal(set(cfg, StringArgumentType.getString(c, "key"), StringArgumentType.getString(c, "value"))));
                                    return 1;
                                }))))));
    }

    static String set(Config c, String k, String v) {
        try {
            switch (k) {
                case "marketCommand" -> c.marketCommand = v;
                case "sellCommand" -> c.sellCommand = v;
                case "priceLineContains" -> c.priceLineContains = v;
                case "priceIsPerUnit" -> c.priceIsPerUnit = Boolean.parseBoolean(v.trim());
                case "sortSlot" -> c.sortSlot = Integer.parseInt(v.trim());
                case "sortClicks" -> c.sortClicks = Integer.parseInt(v.trim());
                case "nextPageSlot" -> c.nextPageSlot = Integer.parseInt(v.trim());
                case "maxPages" -> c.maxPages = Integer.parseInt(v.trim());
                case "actionDelayTicks" -> c.actionDelayTicks = Math.max(2, Integer.parseInt(v.trim()));
                case "refreshDelayTicks" -> c.refreshDelayTicks = Math.max(10, Integer.parseInt(v.trim()));
                case "marketFee" -> c.marketFee = Double.parseDouble(v.trim());
                case "confirmItems" -> c.confirmItems = Arrays.stream(v.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
                default -> { return "Nieznany klucz: " + k; }
            }
            c.save();
            return "Ustawiono " + k + " = " + v;
        } catch (NumberFormatException e) {
            return "Zła wartość.";
        }
    }
}
