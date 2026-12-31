package com.skyblockexp.eztax.command.autocomplete;

import com.skyblockexp.eztax.command.Autocomplete;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class AccountComplete implements Autocomplete {
    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("eztax.command.account")) return List.of();
        Stream<String> options;
        if (args.length == 2) {
            options = Stream.of("set", "disable");
        } else if (args.length == 3 && args[1].equalsIgnoreCase("set")) {
            options = Bukkit.getOnlinePlayers().stream().map(Player::getName);
        } else {
            return List.of();
        }
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }
}
