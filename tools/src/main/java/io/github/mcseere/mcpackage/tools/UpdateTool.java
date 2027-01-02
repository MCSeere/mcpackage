package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Downloads the newer version of every recorded plugin into the update folder, like /package update; they load at the next restart. */
final class UpdateTool implements AgentTool {

    private final MCPackageProvider packages;
    private final PackageToolPort port;

    UpdateTool(MCPackageProvider packages, PackageToolPort port) {
        this.packages = packages;
        this.port = port;
    }

    @Override
    public String getName() {
        return "mcpackage_update";
    }

    @Override
    public List<String> getCategories() {
        return List.of(PackageTools.CATEGORY_ID);
    }

    @Override
    public String getPermission() {
        return Permissions.UPDATE;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
    }

    @Override
    public String getDescription() {
        return "Downloads the newer version of every recorded plugin into the update folder, like /package update; they load at the next restart.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {}}";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.run(this.port, caller, getPermission(), () -> this.packages.update(true).thenApply(ReportText::of));
    }
}
