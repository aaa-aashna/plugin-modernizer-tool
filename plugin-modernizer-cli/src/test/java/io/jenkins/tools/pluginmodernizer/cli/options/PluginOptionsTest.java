package io.jenkins.tools.pluginmodernizer.cli.options;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jenkins.tools.pluginmodernizer.core.config.Config;
import io.jenkins.tools.pluginmodernizer.core.model.ModernizerException;
import io.jenkins.tools.pluginmodernizer.core.model.Plugin;
import java.lang.reflect.Field;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.util.ReflectionUtils;
import picocli.CommandLine;

/**
 * Test for {@link PluginOptions}
 */
public class PluginOptionsTest {

    @Test
    public void testWithoutPluginSetToDefault() {
        Config.Builder builder = Config.builder();
        PluginOptions pluginOptions = new PluginOptions();
        // Test
        assertThrows(
                ModernizerException.class,
                () -> {
                    pluginOptions.config(builder);
                },
                "Path does not contain a Jenkins plugin: .");
    }

    @Test
    public void testWithOnePlugin() throws Exception {

        Config.Builder builder = Config.builder();
        PluginOptions pluginOptions = new PluginOptions();

        // Set one plugin
        Field field = ReflectionUtils.findFields(
                        PluginOptions.class,
                        f -> f.getName().equals("plugins"),
                        ReflectionUtils.HierarchyTraversalMode.TOP_DOWN)
                .get(0);
        field.setAccessible(true);
        field.set(pluginOptions, List.of(Plugin.build("one-plugin")));
        pluginOptions.config(builder);

        // Check only one plugin on the list
        Config config = builder.build();
        assertEquals(1, config.getPlugins().size(), "Only one plugin should be on the list");
        assertEquals("one-plugin", config.getPlugins().get(0).getName(), "Plugin name should be 'one-plugin'");
    }

    @CommandLine.Command
    static class Holder {
        @CommandLine.ArgGroup(exclusive = false)
        PluginOptions options;
    }

    private static Config parse(String... args) {
        Holder holder = new Holder();
        new CommandLine(holder).parseArgs(args);
        Config.Builder builder = Config.builder().withMaintainer(null);
        holder.options.config(builder);
        return builder.build();
    }

    @Test
    public void testMaintainedByDefaultMaintainer() {
        Config config = parse("--maintained-by");
        assertTrue(config.isMaintainedPlugins());
        assertNull(config.getMaintainer());
        assertTrue(config.getPlugins().isEmpty());
    }

    @Test
    public void testMaintainedByGivenMaintainer() {
        Config config = parse("--maintained-by", "jonesbusy");
        assertTrue(config.isMaintainedPlugins());
        assertEquals("jonesbusy", config.getMaintainer());
    }

    @Test
    public void testLabels() {
        assertEquals(List.of(), parse("--maintained-by").getPluginLabels());
        assertEquals(
                List.of("api-plugin", "ui"),
                parse("--maintained-by", "--label", "api-plugin, ui").getPluginLabels());
    }

    @Test
    public void testExcludePluginsCanBeRepeated() {
        Config config = parse(
                "--maintained-by", "--exclude-plugins", "git", "--exclude-plugins", "workflow-job");
        assertEquals(List.of("git", "workflow-job"), config.getExcludedPlugins());
    }

    @Test
    public void testExcludePluginsCanBeUsedWithExplicitPlugins() {
        Config config = parse("--plugins", "git,credentials", "--exclude-plugins", "git");
        assertEquals(List.of("git", "credentials"), config.getPlugins().stream().map(Plugin::getName).toList());
        assertEquals(List.of("git"), config.getExcludedPlugins());
    }

    @Test
    public void testExcludePluginsCanBeUsedWithTopPlugins() {
        Config config = parse("--top-plugins", "10", "--exclude-plugins", "git,workflow-job");
        assertEquals(10, config.getTopPluginsCount());
        assertEquals(List.of("git", "workflow-job"), config.getExcludedPlugins());
    }

    @Test
    public void testExcludePluginsAcceptsOneOrMultipleNames() {
        Config config = parse("--maintained-by", "--exclude-plugins", "git, workflow-job,git");
        assertEquals(List.of("git", "workflow-job"), config.getExcludedPlugins());
    }

    @Test
    public void testExcludePluginsCanBeCombinedWithLabelsAndMaintainer() {
        Config config = parse(
                "--maintained-by", "alice", "--label", "api-plugin, ui", "--exclude-plugins", "git,workflow-job");
        assertEquals("alice", config.getMaintainer());
        assertEquals(List.of("api-plugin", "ui"), config.getPluginLabels());
        assertEquals(List.of("git", "workflow-job"), config.getExcludedPlugins());
    }

    @Test
    public void testExcludePluginsDefaultsToEmpty() {
        assertEquals(List.of(), parse("--maintained-by").getExcludedPlugins());
    }

    @Test
    public void testMaintainedByExcludesPluginList() {
        assertThrows(ModernizerException.class, () -> parse("--maintained-by", "--plugins", "git"));
    }
}
