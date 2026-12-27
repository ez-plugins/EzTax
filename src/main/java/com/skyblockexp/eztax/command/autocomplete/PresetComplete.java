package com.skyblockexp.eztax.command.autocomplete;

import com.skyblockexp.eztax.command.Autocomplete;
import com.skyblockexp.eztax.config.TaxPreset;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.List;

public class PresetComplete implements Autocomplete {
    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        if (args.length != 2 || !sender.hasPermission("eztax.command.preset")) return List.of();
        return Arrays.stream(TaxPreset.values()).map(TaxPreset::id)
                .filter(id -> id.startsWith(args[1].toLowerCase())).toList();
    }
}
