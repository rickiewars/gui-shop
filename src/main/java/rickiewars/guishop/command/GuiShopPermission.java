package rickiewars.guishop.command;

import net.minecraft.commands.CommandSourceStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

//? if >=26.4 {
import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;
//?} else {
/*import me.lucko.fabric.api.permissions.v0.Permissions;
*///?}

/**
 * Vanilla permission levels:
 * 0: Normal player
 * 1: Moderators can bypass spawn protection
 * 2: Gamemasters have access to commands like /scoreboard, /advancement, /function, etc. and can use command blocks
 * 3: Admins have access to most commands including /op and /deop. So effectively these players can do anything.
 * 4: Owner has access to all commands
 */
public enum GuiShopPermission {
    SELL("sell", 2),
    SELL_HAND("sell.hand", 2),
    OPEN("open", 0),
    OPEN_FOR_PLAYER("open.player", 2),
    HELP("help", 2),
    MAIN("main", 0),
    LIST("list", 0),
    LIST_ITEMS("list.items", 2),
    ADD_ITEM("additem", 2),
    REMOVE_ITEM("removeitem", 2),
    CREATE_SHOP("create", 2),
    DELETE_SHOP("delete", 2),
    FORCE_SAVE("forcesave", 2),
    RELOAD("reload", 2),
    BALANCE("balance", 2),
    BALANCE_ADD("balance.add", 3),
    BALANCE_REMOVE("balance.remove", 3),
    BALANCE_SEND("balance.send", 2),
    TEST("test", 3);

    private static final String NAMESPACE = "guishop";

    private final String path;
    private final int defaultLevel;

    GuiShopPermission(String path, int defaultLevel) {
        this.path = path;
        this.defaultLevel = defaultLevel;
    }

    @NotNull
    public Predicate<CommandSourceStack> require() {
        //? if >=26.4 {
        return PermissionPredicates.require(PermissionNode.of(this.key()), PermissionLevel.byId(this.defaultLevel));
        //?} else {
        /*return Permissions.require(this.key(), this.defaultLevel);
        *///?}
    }

    //? if >=26.4 {
    public Identifier key() {
        return Identifier.fromNamespaceAndPath(NAMESPACE, this.path.replace('.', '/'));
    }
    //?} else {
    /*public String key() {
        return NAMESPACE + "." + this.path;
    }
    *///?}

    public int defaultLevel() {
        return this.defaultLevel;
    }
}
