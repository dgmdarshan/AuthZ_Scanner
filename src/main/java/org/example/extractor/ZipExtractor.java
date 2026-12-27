package org.example.extractor;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public  final class ZipExtractor {

    private  static final int MAX_FILES=10_000;
    private static  final long MAX_TOTAL_SIZE= 200L*1024*1024;
    private static final long MAX_FILE_SIZE=25L*1024*1024;
    private static final long MAX_ARCHIVE_SIZE= 100L*1024*1024;

    private static  final int MAX_DEPTH=30;
   private static  final int BUFFER_SIZE=8192;

   private ZipExtractor(){}

    public static ExtractionResult extract(Path zipPath) throws IOException {

       if(!Files.isRegularFile(zipPath) || !Files.isReadable(zipPath)){
           throw new IOException("ZIP file does not exist or is unreadable");
       }

       if(Files.size(zipPath)>MAX_ARCHIVE_SIZE){
          throw new IOException("ZIP exceeds the 100MB archive limit");
       }
       Path extractionDir=Files.createTempDirectory("authzscanner");

       boolean success=false;
       try {
           int fileCount=0;
           long totalSIze=0;

           try(ZipFile zipFile=new ZipFile(zipPath.toFile())){
               Enumeration<? extends ZipEntry> entries=zipFile.entries();
               while(entries.hasMoreElements()){
                   ZipEntry entry=entries.nextElement();
                   fileCount++;

                   if(fileCount>MAX_FILES){
                       throw new IOException("ZIP contains too many entries");
                   }
                   String entryName=entry.getName();

                   if(entryName.indexOf('\0')>0 ||entryName.contains("\\")){
                       throw new IOException("Invalid ZIP entry name");
                   }

                   Path target= extractionDir.resolve(entryName).normalize();

                   if(!target.startsWith(extractionDir)|| target.equals(extractionDir)){
                       throw new IOException("Unsafe ZIP entry:"+entryName);
                   }

                   int depth=extractionDir.relativize(target).getNameCount();
                   if(depth>MAX_DEPTH){
                       throw new IOException("ZIP directory nesting too deep..");
                   }
                       if(entry.isDirectory()){
                           Files.createDirectories(target);
                           continue;
                       }
                       long declareSize= entry.getSize();
                       if(declareSize>MAX_FILE_SIZE){
                           throw new IOException("ZIP entry exceeds file size limit.");
                       }

                   Files.createDirectories(target.getParent());
                       long extractedSize=0;
                       try(InputStream input=zipFile.getInputStream(entry);

                           OutputStream output=Files.newOutputStream(target,
                                   StandardOpenOption.CREATE_NEW,
                                   StandardOpenOption.WRITE
                           )

                       ){
                           byte[] buffer=new byte[BUFFER_SIZE];
                           int bytesRead;

                           while((bytesRead=input.read(buffer))!=-1){
                               extractedSize+=bytesRead;
                               totalSIze+= bytesRead;

                               if(extractedSize>MAX_FILE_SIZE){
                                   throw new IOException("Extracted file too large");
                               }

                               output.write(buffer,
                                       0,
                                       bytesRead);

                           }
                       }
               }
           }
           success=true;
           return  new ExtractionResult(extractionDir,fileCount,totalSIze);
       }finally {
           {
               if(!success){
                   deleteDirectory(extractionDir);
               }
           }
       }


    }

    public static  void deleteDirectory(Path directory)throws IOException
    {
if (!Files.exists(directory)){
    return;
}
try(var stream=Files.walk(directory)){
    var paths=stream.sorted(java.util.Comparator.reverseOrder()).toList();

    for (Path path: paths){
        Files.deleteIfExists(path);
    }
}

    }

    public record ExtractionResult(
            Path directory,
            int entryCount,
            long totalBytes
    ){

    }

}
