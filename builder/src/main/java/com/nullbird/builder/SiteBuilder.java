package com.nullbird.builder;

import com.github.mustachejava.DefaultMustacheFactory;
import com.github.mustachejava.Mustache;
import com.github.mustachejava.MustacheFactory;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Renders the static pages of the site.
 *
 * <ul>
 *   <li>{@code web/pages/**}{@code /*.mustache} is rendered to {@code dist/**}{@code /*.html}</li>
 *   <li>{@code web/assets/**} is copied as-is to {@code dist/assets/**}</li>
 *   <li>{@code web/templates/} holds the layout and partials shared with the blog server</li>
 * </ul>
 *
 * Usage: {@code SiteBuilder <webDir> <outputDir>}
 */
public final class SiteBuilder {

    private static final String PAGE_EXTENSION = ".mustache";

    private final Path webDir;
    private final Path outDir;
    private final MustacheFactory mustacheFactory;

    public SiteBuilder(Path webDir, Path outDir) {
        this.webDir = webDir.toAbsolutePath().normalize();
        this.outDir = outDir.toAbsolutePath().normalize();
        // Template names are resolved from web/, e.g. {{</templates/layout}}
        this.mustacheFactory = new DefaultMustacheFactory(this.webDir.toFile());
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("Usage: SiteBuilder <webDir> <outputDir>");
            System.exit(1);
        }
        new SiteBuilder(Path.of(args[0]), Path.of(args[1])).build();
    }

    public void build() throws IOException {
        deleteRecursively(outDir);
        Files.createDirectories(outDir);
        int pages = renderPages();
        int assets = copyAssets();
        System.out.printf("Site built in %s: %d page(s), %d asset(s)%n", outDir, pages, assets);
    }

    private int renderPages() throws IOException {
        Path pagesDir = webDir.resolve("pages");
        List<Path> sources;
        try (Stream<Path> files = Files.walk(pagesDir)) {
            sources = files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(PAGE_EXTENSION))
                    .toList();
        }
        for (Path source : sources) {
            Path relative = pagesDir.relativize(source);
            String htmlName = relative.toString().replaceFirst("\\.mustache$", ".html");
            Path target = outDir.resolve(htmlName);
            Files.createDirectories(target.getParent());

            String templateName = webDir.relativize(source).toString().replace('\\', '/');
            Mustache mustache = mustacheFactory.compile(templateName);
            try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
                mustache.execute(writer, contextFor(relative)).flush();
            }
        }
        return sources.size();
    }

    /** Data available to every page template. */
    private Map<String, Object> contextFor(Path relativePage) {
        // Relative prefix to the site root, so pages work both from a server and from file://
        int depth = relativePage.getNameCount() - 1;
        String root = depth == 0 ? "./" : "../".repeat(depth);
        return Map.of(
                "root", root,
                "year", Year.now().getValue()
        );
    }

    private int copyAssets() throws IOException {
        Path assetsDir = webDir.resolve("assets");
        if (!Files.isDirectory(assetsDir)) {
            return 0;
        }
        List<Path> assets;
        try (Stream<Path> files = Files.walk(assetsDir)) {
            assets = files.filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().startsWith("."))
                    .toList();
        }
        for (Path asset : assets) {
            Path target = outDir.resolve("assets").resolve(assetsDir.relativize(asset).toString());
            Files.createDirectories(target.getParent());
            Files.copy(asset, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return assets.size();
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path p : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }
}
