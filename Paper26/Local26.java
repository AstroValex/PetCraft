import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.security.*;
import java.io.*;
class Local26 {
 static final String BASE="https://raw.githubusercontent.com/AstroValex/PetCraft/main/Paper26/";
 static String hash(Path p)throws Exception{
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p)));
 }
 static void fetch(String file,Path target)throws Exception{
    String curl=System.getenv("SystemRoot")==null?"curl":Path.of(System.getenv("SystemRoot"),"System32","curl.exe").toString();
    int status=new ProcessBuilder(curl,"-q","-fsS","--max-time","45","--retry","1","-o",target.toString(),BASE+file+"?v="+System.currentTimeMillis()).inheritIO().start().waitFor();
    if(status!=0)throw new IOException("Download failed: "+file);
 }
 static void replace(Path src,Path dest)throws Exception{
    Files.move(src,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
 }
 static Path asset(Path cache,String file,String sha)throws Exception{
    if(!sha.matches("[a-f0-9]{64}"))throw new IOException("Bad checksum");
    Path cached=cache.resolve(sha);
    if(!Files.exists(cached)||!sha.equals(hash(cached))){
        Path tmp=Files.createTempFile(cache,"get-",".tmp");
        try{
            fetch(file,tmp);
            if(!sha.equals(hash(tmp)))throw new IOException("Checksum failed: "+file);
            replace(tmp,cached);
        }finally{Files.deleteIfExists(tmp);}
    }
    return cached;
 }
 static String[] release(Path cache)throws Exception{
    Path last=cache.resolve("current"),tmp=Files.createTempFile(cache,"release-",".tmp");
    try{
        fetch("release.txt",tmp);
        String[] v=Files.readString(tmp).trim().split("\\s+");
        if(v.length!=4||!v[0].matches("[0-9]{1,9}")||!v[1].matches("[0-9.]+"))throw new IOException("Bad release");
        if(Files.exists(last)&&Integer.parseInt(v[0])<Integer.parseInt(Files.readString(last).split(" ")[0]))throw new IOException("Older release");
        Path jar=asset(cache,"PetCraft.jar",v[2]);
        Path pack=asset(cache,"Grove-26-402.zip",v[3]);
        try(var j=new JarFile(jar.toFile());var z=new java.util.zip.ZipFile(pack.toFile())){
            if(j.getEntry("hop/Hop.class")==null||z.getEntry("pack.mcmeta")==null||
               !new String(j.getInputStream(j.getEntry("plugin.yml")).readAllBytes()).lines().anyMatch(("version: "+v[1])::equals))
                throw new IOException("Release contents invalid");
        }
        replace(tmp,last);return v;
    }catch(Exception ex){
        if(!Files.exists(last))throw ex;
        System.out.println("Using last verified version: "+ex);
        String[] v=Files.readString(last).trim().split("\\s+");
        for(int i=2;i<=3;i++)if(!v[i].matches("[a-f0-9]{64}")||!hash(cache.resolve(v[i])).equals(v[i]))throw ex;
        return v;
    }finally{Files.deleteIfExists(tmp);}
 }
 public static void main(String[] args)throws Exception{
    if(Runtime.version().feature()<25)throw new IOException("Run with Java 25. Found "+Runtime.version());
    Path paper=Path.of("paper.jar");
    if(!Files.exists(paper)){
        try(var files=Files.list(Path.of("."))){
            var matches=files.filter(f->f.getFileName().toString().matches("paper-26[.]3-[0-9]+[.]jar")).toList();
            if(matches.size()!=1)throw new IOException("Place one Paper 26.3 download beside START.bat");
            paper=matches.getFirst();
        }
    }
    try(var jar=new JarFile(paper.toFile())){
        var v=jar.getEntry("META-INF/versions.list");
        if(v==null||!new String(jar.getInputStream(v).readAllBytes()).contains("\t26.3\t"))
            throw new IOException("Expected Paper 26.3");
    }
    Path dir=Path.of("Local-26.3").toAbsolutePath();
    if(!Files.exists(dir)){
        Files.createDirectory(dir);
        Files.writeString(dir.resolve("server.properties"),"server-ip=127.0.0.1\nonline-mode=true\nserver-port=25565\n",StandardOpenOption.CREATE_NEW);
        Files.writeString(dir.resolve("eula.txt"),"# https://aka.ms/MinecraftEULA\neula=false\n",StandardOpenOption.CREATE_NEW);
        Files.createFile(dir.resolve(".petcraft26"));
    }
    if(!Files.exists(dir.resolve(".petcraft26")))throw new IOException("Use a fresh folder.");
    Path plugin=Files.createDirectories(dir.resolve("plugins")).resolve("HopAround.jar");
    Path cache=Files.createDirectories(dir.resolve("petcraft-updates"));
    while(true){
    System.out.println("Checking GitHub for PetCraft updates...");
    String[] v=release(cache);
    Path bundle=cache.resolve(v[2]);
    if(!Files.exists(plugin))Files.copy(bundle,plugin);
    if(Files.mismatch(plugin,bundle)!=-1){
        String old=hash(plugin);
        if(!old.equals("110187b7e447dc933a7a995ed305be92b6a9fbca9343a5df988f9fbef2a18090")&&
           !old.equals("327e9887998aa4ab3a4a6847afd7964aee0f9054e74b568c45b6237e7d2c2d5c")&&!Files.isRegularFile(cache.resolve(old)))
            throw new IOException("Unrecognized plugin. No changes made. Use a fresh folder.");
        Path backup=Files.createDirectories(dir.resolve("backups")).resolve("HopAround-"+System.currentTimeMillis()+".jar");
        Files.copy(plugin,backup);
        Path staged=Files.createTempFile(dir,"plugin-",".tmp");
        Files.copy(bundle,staged,StandardCopyOption.REPLACE_EXISTING);
        Files.move(staged,plugin,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        System.out.println("Saved previous plugin to "+backup);
    }
    byte[] pack=Files.readAllBytes(cache.resolve(v[3]));
    String token=UUID.randomUUID().toString();
    var props=new Properties();
    try(var in=Files.newInputStream(dir.resolve("eula.txt"))){props.load(in);}
    if(!Boolean.parseBoolean(props.getProperty("eula"))){
        System.out.println("Read https://aka.ms/MinecraftEULA and if you agree, set eula=true in Local-26.3/eula.txt. Then run START again.");
        return;
    }
    var http=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
    http.createContext("/Grove-26-402.zip",e->{
        try(e){
            e.getResponseHeaders().set("Content-Type","application/zip");
            e.sendResponseHeaders(200,pack.length);
            e.getResponseBody().write(pack);
        }
    });
    http.start();
    try{
        String url="http://127.0.0.1:"+http.getAddress().getPort()+"/Grove-26-402.zip";
        System.out.println("PetCraft "+v[1]+" local test | Java "+Runtime.version()+" | "+paper);
        var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-Dpetcraft.restartToken="+token,"-Dpetcraft.packUrl="+url,"-Xms1G","-Xmx3G","-jar",paper.toAbsolutePath().toString(),"--nogui")
            .directory(dir.toFile()).inheritIO().start();
        if(process.waitFor()!=0)throw new IOException("Paper exited with an error. Check Local-26.3/logs/latest.log");
    }finally{http.stop(0);}
    Path marker=dir.resolve(".petcraft-restart");
    if(!Files.isRegularFile(marker)||!token.equals(Files.readString(marker)))return;
    Files.delete(marker);
    }
 }
}
