package io.github.mcseere.mcpackage.api;

/**
 * Every permission node MCPackage checks, named once.
 *
 * <p>Each node is {@value #PREFIX} followed by what it grants, and
 * {@value #ALL} grants them all. The command and the AI tools check the same
 * nodes, so a player the server will not let search with {@code /package search}
 * cannot have an AI search for them either. The nodes are declared, with their
 * defaults, in the engine's {@code plugin.yml}.</p>
 */
public final class Permissions {

    /**
     * The prefix every node carries: {@code {org}.{repository}.}.
     */
    public static final String PREFIX = "mcseere.mcpackage.";

    /**
     * Grants every node below.
     */
    public static final String ALL = PREFIX + "*";

    /**
     * Lets a sender run {@code /mcpackage} at all; the command declares it in
     * {@code plugin.yml}, so a sender without it never sees the command. Every
     * subcommand node grants it as a child, so holding any one of them is enough.
     */
    public static final String COMMAND = PREFIX + "command";

    /**
     * Grants {@code /package help}.
     */
    public static final String HELP = PREFIX + "help";

    /**
     * Grants {@code /package search} and the discovery, version and dependency tools.
     */
    public static final String SEARCH = PREFIX + "search";

    /**
     * Grants {@code /package install} and the download tools.
     */
    public static final String INSTALL = PREFIX + "install";

    /**
     * Grants {@code /package update}.
     */
    public static final String UPDATE = PREFIX + "update";

    /**
     * Grants {@code /package uninstall}.
     */
    public static final String UNINSTALL = PREFIX + "uninstall";

    /**
     * Grants {@code /package list} and the list tool.
     */
    public static final String LIST = PREFIX + "list";

    /**
     * Grants {@code /package reload}.
     */
    public static final String RELOAD = PREFIX + "reload";

    /**
     * Check for a newer version of MCPackage with {@code /mcpackage version check}.
     */
    public static final String VERSION = PREFIX + "version";

    /**
     * Prevents instantiation: this class is a holder of node constants.
     */
    private Permissions() {
    }
}
