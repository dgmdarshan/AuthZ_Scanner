package org.example.discovery;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public  final class JavaFileDiscovery {
    private static  final int MAX_JAVA_FILES=10_000;
    private  static  final Set<String> EXCLUDED_DIRECTORIES=Set.of(
            "target",
            "build",
            ".git",
            ".idea",
            ".gradle",
            "node_modules",
            "test",
            "tests"
    );

    private JavaFileDiscovery(){}

    public static List<Path> discover(Path projectRoot) throws IOException {

        if(projectRoot==null|| !Files.isDirectory(projectRoot, LinkOption.NOFOLLOW_LINKS)){
            throw new IOException("Invalid project directory");
        }
        Path normalizeRoot= projectRoot.toAbsolutePath().normalize();
        List<Path> javaFiles=new ArrayList<>();


        Files.walkFileTree(normalizeRoot,new SimpleFileVisitor<>(){
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs){
                if(!dir.equals(normalizeRoot)){
                    String directoryName=dir.getFileName().toString().toLowerCase(Locale.ROOT);
                    if(EXCLUDED_DIRECTORIES.contains(directoryName)){
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                }
                return  FileVisitResult.CONTINUE;
            }
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)throws IOException{
                if(!attrs.isRegularFile()){
                    return FileVisitResult.CONTINUE;
                }
                String fileName=file.getFileName().toString();
                if(fileName.endsWith(".java")&& isProductionSource(file)){
                    javaFiles.add(file);
                    if(javaFiles.size()>MAX_JAVA_FILES){
                        throw new IOException("Too many java source files");
                    }
                }
                return  FileVisitResult.CONTINUE;

            }
        });
        javaFiles.sort(Comparator.comparing(Path::toString));

        return  List.copyOf(javaFiles);
    }


    private static boolean isProductionSource(Path file){
        String normalized=file.toString().replace('\\','/');
        return  normalized.contains("src/main/java");
    }

}
