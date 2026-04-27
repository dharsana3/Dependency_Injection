package com.minispring.scanner;

import com.minispring.exception.MiniSpringException;

import java.io.File;
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Discovers classes under a base package using the application ClassLoader.
 *
 * Internal idea:
 * - Convert base package "a.b.c" -> path "a/b/c"
 * - Ask ClassLoader for resources at that path
 * - For "file:" URLs, recursively walk the directory and collect *.class files
 * - Convert each class file to fully qualified name and load it with Class.forName
 *
 * This implementation supports both:
 * - filesystem scanning (IDE / exploded classes)
 * - basic jar scanning (running as an executable jar)
 */
public class ClassPathScanner {

    public Set<Class<?>> scan(String basePackage) {
        String path = basePackage.replace('.', '/');
        ClassLoader cl = Thread.currentThread().getContextClassLoader();

        try {
            Enumeration<URL> resources = cl.getResources(path);
            Set<Class<?>> classes = new LinkedHashSet<>();

            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                if ("file".equals(url.getProtocol())) {
                    String decoded = URLDecoder.decode(url.getFile(), StandardCharsets.UTF_8);
                    File dir = new File(decoded);
                    if (!dir.exists() || !dir.isDirectory()) {
                        continue;
                    }
                    scanDirectory(basePackage, dir, classes);
                } else if ("jar".equals(url.getProtocol())) {
                    scanJar(url, path, classes);
                }
            }

            return classes;
        } catch (IOException e) {
            throw new MiniSpringException("Failed to scan classpath for basePackage=" + basePackage, e);
        }
    }

    private void scanJar(URL packageUrl, String packagePath, Set<Class<?>> out) {
        try {
            JarURLConnection conn = (JarURLConnection) packageUrl.openConnection();
            try (JarFile jarFile = conn.getJarFile()) {
                Enumeration<JarEntry> entries = jarFile.entries();
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (!name.startsWith(packagePath)) continue;
                    if (!name.endsWith(".class")) continue;
                    if (name.contains("$")) continue;

                    String className = name.substring(0, name.length() - ".class".length())
                            .replace('/', '.');
                    try {
                        out.add(Class.forName(className));
                    } catch (ClassNotFoundException e) {
                        throw new MiniSpringException("Class not found during jar scanning: " + className, e);
                    }
                }
            }
        } catch (IOException e) {
            throw new MiniSpringException("Failed to scan jar for package path: " + packagePath, e);
        }
    }

    private void scanDirectory(String basePackage, File directory, Set<Class<?>> out) {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                scanDirectory(basePackage + "." + file.getName(), file, out);
                continue;
            }

            String name = file.getName();
            if (!name.endsWith(".class")) continue;

            String simple = name.substring(0, name.length() - ".class".length());
            if (simple.contains("$")) {
                // skip inner/anonymous classes for clarity
                continue;
            }

            String className = basePackage + "." + simple;
            try {
                out.add(Class.forName(className));
            } catch (ClassNotFoundException e) {
                throw new MiniSpringException("Class not found during scanning: " + className, e);
            }
        }
    }
}

