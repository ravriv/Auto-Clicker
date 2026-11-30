package me.ravriv.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class acCommands extends CommandBase {
  public String getCommandName() {
    return "ac";
  }

  public String getCommandUsage(ICommandSender sender) {
    return "/" + getCommandName();
  }

  public void processCommand(ICommandSender sender, String[] args) {
    MinecraftForge.EVENT_BUS.register(this);
  }

  public boolean canCommandSenderUseCommand(ICommandSender sender) {
    return true;
  }

  @SubscribeEvent
  public void onClientTick(TickEvent.ClientTickEvent event) {
    Minecraft.getMinecraft().displayGuiScreen(new acGui());
    MinecraftForge.EVENT_BUS.unregister(this);
  }
}