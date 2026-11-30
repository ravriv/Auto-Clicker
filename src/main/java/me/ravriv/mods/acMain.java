package me.ravriv.mods;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import me.ravriv.mods.gui.CpsSlider;
import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

@Mod(modid = "acMod", name = "Auto Clicker", version = "1.0", acceptedMinecraftVersions = "[1.8.9]", clientSideOnly = true)
public class acMain {
  private static final Logger LOG = LogManager.getLogger("Auto Clicker");
  private static final Path CONFIG = Minecraft.getMinecraft().mcDataDir.toPath().resolve("config/autoClicker.cfg");
  private static final int DEFAULT_MOUSE_HOLD = 100;
  private static List<String> lastSaved;

  public static boolean toggled;
  public static boolean checkWeapons;
  public static boolean leftToggled;
  public static boolean rightToggled;
  public static boolean checkBlocks;
  public static int lmin = 10;
  public static int lmax = 24;
  public static int rmin = 6;
  public static int rmax = 12;
  static int mouseHold = DEFAULT_MOUSE_HOLD; // Milliseconds for either physical button.

  public static AutoClicker reg;

  @EventHandler
  public void init(FMLInitializationEvent event) {
    loadConfig();
    reg = new AutoClicker();
    ClientCommandHandler.instance.registerCommand(new acCommands());
  }

  private static void loadConfig() {
    List<String> lines;
    try {
      lines = Files.readAllLines(CONFIG, StandardCharsets.UTF_8);
    } catch (NoSuchFileException missing) {
      return;
    } catch (IOException ex) {
        LOG.warn("Could not read {}", CONFIG, ex);
      return;
    }

    for (String line : lines) {
      int colon = line.indexOf(':');
      if (colon < 0) continue;
      String value = line.substring(colon + 1).trim();
      switch (line.substring(0, colon).trim()) {
        case "leftToggled":  leftToggled = bool(value, leftToggled); break;
        case "rightToggled": rightToggled = bool(value, rightToggled); break;
        case "weapons":      checkWeapons = bool(value, checkWeapons); break;
        case "blocks":       checkBlocks = bool(value, checkBlocks); break;
        case "lminCPS":      lmin = integer(value, lmin); break;
        case "lmaxCPS":      lmax = integer(value, lmax); break;
        case "rminCPS":      rmin = integer(value, rmin); break;
        case "rmaxCPS":      rmax = integer(value, rmax); break;
        case "mouseHold":    mouseHold = integer(value, mouseHold); break;
        default: break;
      }
    }

    lmin = MathHelper.clamp_int(lmin, CpsSlider.MIN_CPS, CpsSlider.MAX_CPS - 1);
    rmin = MathHelper.clamp_int(rmin, CpsSlider.MIN_CPS, CpsSlider.MAX_CPS - 1);
    lmax = MathHelper.clamp_int(lmax, lmin + 1, CpsSlider.MAX_CPS);
    rmax = MathHelper.clamp_int(rmax, rmin + 1, CpsSlider.MAX_CPS);
    if (mouseHold < 1 || mouseHold >= 130) mouseHold = DEFAULT_MOUSE_HOLD;

    lastSaved = lines.equals(settingsLines()) ? lines : null;
  }

  private static boolean bool(String value, boolean fallback) {
    if ("true".equalsIgnoreCase(value)) return true;
    if ("false".equalsIgnoreCase(value)) return false;
    return fallback;
  }

  private static int integer(String value, int fallback) {
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException invalid) {
      return fallback;
    }
  }

  private static List<String> settingsLines() {
    return Arrays.asList(
            "leftToggled: " + leftToggled, "rightToggled: " + rightToggled,
            "lminCPS: " + lmin, "lmaxCPS: " + lmax,
            "rminCPS: " + rmin, "rmaxCPS: " + rmax,
            "weapons: " + checkWeapons, "blocks: " + checkBlocks,
            "mouseHold: " + mouseHold);
  }

  public static synchronized void saveConfig() {
    List<String> settings = settingsLines();
    if (settings.equals(lastSaved) && Files.isRegularFile(CONFIG)) return;

    try {
      Files.createDirectories(CONFIG.getParent());
      Path temp = Files.createTempFile(CONFIG.getParent(), "autoClicker-", ".tmp");
      try {
        Files.write(temp, settings, StandardCharsets.UTF_8);
        try {
          Files.move(temp, CONFIG, ATOMIC_MOVE, REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
          Files.move(temp, CONFIG, REPLACE_EXISTING);
        }
        lastSaved = settings;
      } finally {
        Files.deleteIfExists(temp);
      }
    } catch (IOException ex) {
        LOG.warn("Could not save {}", CONFIG, ex);
    }
  }
}
