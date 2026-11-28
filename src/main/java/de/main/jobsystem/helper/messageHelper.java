package de.main.jobsystem.helper;

import de.main.jobsystem.Jobsystem;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class messageHelper {

    public static void sendPlayerMessage(Player p, String message)
    {
        p.sendMessage(getPrefix() + message);
    }

    public static String getPrefix()
    {
        return Jobsystem.getInstance().messages.getString("messages.prefix","§6§lBLOCKHIVE §7»");
    }
}
