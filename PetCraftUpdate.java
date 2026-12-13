import java.nio.file.*;
import java.net.*;
import java.net.http.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.jar.*;
import java.nio.charset.StandardCharsets;
class PetCraftUpdate {
 static Path live=Path.of("plugins","HopAround.jar");
 static String url="https://raw.githubusercontent.com/AstroValex/PetCraft/main/";
 static byte[] fetch(String file)throws Exception{
  var client=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(6)).build();
  var res=client.send(HttpRequest.newBuilder(URI.create(url+file)).timeout(Duration.ofSeconds(20)).build(),HttpResponse.BodyHandlers.ofByteArray());
  if(res.statusCode()!=200)throw new Exception("GitHub HTTP "+res.statusCode());
  return res.body();
 }
 static String hash(byte[] b)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}
 static long version(Path p)throws Exception{
  try(var jar=new JarFile(p.toFile())){
   String s=new String(jar.getInputStream(jar.getJarEntry("plugin.yml")).readAllBytes(),StandardCharsets.UTF_8);
   if(!s.lines().anyMatch("name: HopAround"::equals)||jar.getEntry("hop/Hop.class")==null)throw new Exception("Unexpected plugin");
   String v=s.lines().filter(l->l.startsWith("version: ")).findFirst().orElseThrow().substring(9).trim();
   if(!v.matches("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}"))throw new Exception("Invalid version");
   long n=0;for(String x:v.split("\\."))n=n*10000+Integer.parseInt(x);return n;
  }
 }
 static void install(byte[] b)throws Exception{
  Path tmp=Files.createTempFile(live.getParent(),"petcraft",".tmp");
  try{
   Files.write(tmp,b);
   long v=version(tmp);
   if(Files.exists(live)){
    if(version(live)>=v)return;
    Files.createDirectories(Path.of("PetCraftBackups"));
    Files.copy(live,Path.of("PetCraftBackups","HopAround-"+System.currentTimeMillis()+".jar"));
   }
   Files.move(tmp,live,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   System.out.println("PetCraft plugin upgraded.");
  }finally{Files.deleteIfExists(tmp);}
 }
 public static void main(String[] args)throws Exception{
  Files.createDirectories(live.getParent());
  if(Files.exists(Path.of("plugins","PetCraft.jar")))throw new Exception("Remove duplicate plugins/PetCraft.jar first.");
  Path bundle=Path.of("PetCraft.jar");
  boolean offline=Boolean.getBoolean("petcraft.local")||Files.exists(Path.of("offline.txt"));
  if(Files.isRegularFile(bundle))install(Files.readAllBytes(bundle));
  if(!offline)try{
   String sha=new String(fetch("PetCraft.jar.sha256"),StandardCharsets.US_ASCII).trim().split("\\s+")[0];
   if(!sha.matches("[a-fA-F0-9]{64}"))throw new Exception("Bad checksum file");
   if(!Files.isRegularFile(live)||!sha.equalsIgnoreCase(hash(Files.readAllBytes(live)))){
    byte[] b=fetch("PetCraft.jar");
    if(!sha.equalsIgnoreCase(hash(b)))throw new Exception("Checksum mismatch");
    install(b);
   }
  }catch(Exception e){System.out.println("No verified update ("+e.toString()+").");}
  if(!Files.isRegularFile(live))throw new Exception("Place PetCraft.jar beside paper.jar and restart."+(offline?" Automatic download disabled by offline.txt.":""));
  long v=version(live);
  System.out.println("PetCraft ready "+(v/100000000)+"."+(v/10000%10000)+"."+(v%10000));
 }
}
