package de.main.jobsystem.Listener;

import de.main.jobsystem.Jobsystem;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static de.main.jobsystem.helper.messageHelper.getPrefix;
import static de.main.jobsystem.helper.messageHelper.sendPlayerMessage;

public class blockbreaklistener implements Listener {
    private final Map<Material,double[]> minerBlocks = Map.of(
            Material.STONE,new double[]{1,1},
            Material.DEEPSLATE,new double[]{1,1},
            Material.COAL_ORE,new double[]{1,1},
            Material.DIRT,new double[]{1,1}
    );

    private final Map<Material,double[]> diggerBlocks = Map.of(
            Material.SAND,new double[]{1,1},
            Material.GRAVEL,new double[]{1,1},
            Material.GRASS_BLOCK,new double[]{1,1},
            Material.DIRT,new double[]{1,1}
    );

    private final Map<Material,double[]> woodcutterBlocks = Map.of(
            Material.OAK_LOG,new double[]{1,1}
    );


    @EventHandler
    public void OnBlockBreak(BlockBreakEvent e)
    {
        // Erstellt Variablen
        Material brokenBlock = e.getBlock().getType();
        Player p = e.getPlayer();
        UUID uuid = p.getUniqueId();

        // Configs
        FileConfiguration cfg = Jobsystem.getInstance().playerdata;
        FileConfiguration cfgMessages = Jobsystem.getInstance().messages;
        String path = "players." + uuid + ".statistics.blocks." + brokenBlock.name();
        String forbiddenMessage = cfgMessages.getString("messages.forbidden");

        // Verbotene Welt
        if (!p.getWorld().getName().equalsIgnoreCase("Farmwelt") && !p.isOp())
        {
            sendPlayerMessage(p,"§cFehler bitte gehe in die Farmwelt!");
            return;
        }

        // Holt Anzahl aus Config
        int amount = cfg.getInt(path,0);
        amount++;
        cfg.set(path,amount);

        // Speichert es auf der Festplatte
        Jobsystem.getInstance().savePlayerdata();

        // Sucht passenden Job
        handleJob(brokenBlock,p.getUniqueId());
    }

    private void handleJob(Material brokenBlock,UUID uuid)
    {
        // Erstellt empty Strings
        String currentJob = null;
        String displayJob = null;

        if (minerBlocks.containsKey(brokenBlock))
            currentJob = "Minerjob";
        else if (diggerBlocks.containsKey(brokenBlock))
            currentJob = "Diggerjob";
        else if (woodcutterBlocks.containsKey(brokenBlock))
            currentJob = "Woodcutter";

        switch (currentJob.toLowerCase())
        {
            case "minerjob":
                displayJob = "Miner";
                break;

            case "diggerjob":
                displayJob = "Gräber";
                break;

            case "woodcutter":
                displayJob = "Holzfäller";
                break;

            default:
                displayJob = "§cEs ist ein Fehler aufgetreten!";
                break;
        }



        // XP des abgebauten Blockes
        double[] reward = null;
        if (minerBlocks.containsKey(brokenBlock))
            reward = minerBlocks.get(brokenBlock);
        else if (diggerBlocks.containsKey(brokenBlock))
            reward = diggerBlocks.get(brokenBlock);
        else if (woodcutterBlocks.containsKey(brokenBlock))
            reward = woodcutterBlocks.get(brokenBlock);

        int xpToAdd = 0;

        Player p = Bukkit.getPlayer(uuid);
        if (p == null)
        {
            Bukkit.getLogger().info("Der Spieler" + p.getName() + " ist offline gegangen!");
            return;
        }

        if (reward != null)
            xpToAdd = (int) reward[0];
        else
        {
            sendPlayerMessage(p,"Es ist ein Fehler aufgetreten!");
            return;
        }

        // Holt sich alle Konfigurations-Datein
        FileConfiguration cfg = Jobsystem.getInstance().getConfig();
        FileConfiguration cfgMessages = Jobsystem.getInstance().messages;

        // Holt sich wichtige Strings
        String no_level_found = cfgMessages.getString("messages.no_config_found_error","Sorry, no level found");
        String prefix = cfgMessages.getString("messages.prefix", "§6§lBlockhive ");

        List<Integer> levels = cfg.getIntegerList("jobsettings." + currentJob + ".level");
        if (levels.isEmpty())
        {
            sendPlayerMessage(p, no_level_found);
            return;
        }

        String path = "players." + uuid + "." + currentJob;
        String currentLevelConfig = path + ".level";
        String currentBoosterPath = "booster.active";
        String brokenBlocksPath = path + ".brokenblocks";

        FileConfiguration cfgPlayerData = Jobsystem.getInstance().playerdata;
        if (cfgPlayerData == null)
            return;

        List<String> currentBooster = cfg.getStringList(currentBoosterPath);

        int boosterMultiplikator = 1;
        if (currentBooster.contains("xp"))
            boosterMultiplikator = 2;

        // Aktueller Stand der XP
        int xp = cfgPlayerData.getInt(path + ".xp");
        int globalXP = cfgPlayerData.getInt(path + ".globalxp");

        int currentLevel = cfgPlayerData.getInt(currentLevelConfig,1);

        // Geld abhängig vom aktuellen Level
        double moneyToAdd = cfg.getDouble("jobsettings." + currentJob + ".money." + currentLevel, 0.0);
        if (currentBooster.contains("geld"))
            moneyToAdd *= 2;

        // Aktuelle XP + XP des abgebauten Blockes
        xp += xpToAdd * boosterMultiplikator;
        globalXP += xpToAdd;

        // Holt sich aus dem Array die needed XP
        int xpNeeded = levels.get(currentLevel - 1);

        // Falls genug XP für ein Levelup da sind
        if (xp >= xpNeeded)
        {
            if (currentLevel < levels.size())
            {
                currentLevel += 1;
                xp = 0;

                xpNeeded = levels.get(currentLevel - 1);
                // Zeigt Level UP
                sendLevelUp(p,currentLevel,currentJob);
            }
            else
            {
                // Max Level erreicht!
                xp = xpNeeded;
                return;
            }

        }

        double brokenBlocks = cfgPlayerData.getDouble(brokenBlocksPath);
        brokenBlocks++;

        // Setzt es in den RAM
        cfgPlayerData.set(path + ".xp",xp);
        cfgPlayerData.set(path + ".globalxp",globalXP);
        cfgPlayerData.set(currentLevelConfig,currentLevel);
        cfgPlayerData.set(brokenBlocksPath,brokenBlocks);

        // Setzt es auf die Festplatte
        Jobsystem.getInstance().savePlayerdata();
        Jobsystem.getInstance().saveConfig();

        sendActionbar(p,xp,xpNeeded,moneyToAdd,currentLevel,displayJob,xpToAdd * boosterMultiplikator);
    }

    private void sendLevelUp(Player p, int level, String displayJob)
    {
        p.sendTitle("§d§lLEVEL UP","§fneues Level freigeschalten!");
        p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_DEATH,0.1f,1.0f);

        if (level >= 1)
        {
            Bukkit.broadcastMessage("§7»");
            Bukkit.broadcastMessage(getPrefix() + " §e" + p.getName() + " ist nun Level " + level + " im §n" + displayJob + "§r§e!");
            Bukkit.broadcastMessage("§7»");
        }
    }

    private void sendActionbar(Player p,int xp,int xpNeeded,double moneyToAdd,int currentLevel,String displayJob,double xpToAdd)
    {
        p.sendActionBar("§e+" + xpToAdd + " XP §8§l▪ §a+"+ moneyToAdd  + "$ §8§l▪ §b" + displayJob + " §8§l▪ §7Level " + currentLevel + " §8▪ §7" + xp + "/" + xpNeeded + "XP");
    }
}
