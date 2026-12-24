package vn.edu.atbm.mssv1150080127.experiment;

import vn.edu.atbm.mssv1150080127.crypto.*;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.Instant;
import java.util.*;

/** Published corpus bytes, two payload ciphers, two distinct timing scopes.
 * Raw AEAD excludes key/nonce generation but includes JCA context initialization.
 * Package timing includes OAEP, fresh session key/nonce, framing and selected GZIP/PSS.
 * Same files and parameters in all JVMs; seeds change scheduling only.
 */
public final class CorpusBenchmark {
    private record Input(String corpus,String file,Path path,int size,String hash) {}
    private record Mode(PayloadCipher cipher,boolean gzip,boolean signed) {
        String id(){return cipher.name()+"_"+(gzip?"GZIP":"PLAIN")+"_"+(signed?"PSS":"UNSIGNED");}
    }
    private static final java.lang.management.ThreadMXBean CPU=ManagementFactory.getThreadMXBean();
    private static final com.sun.management.ThreadMXBean ALLOC=CPU instanceof com.sun.management.ThreadMXBean b?b:null;
    private static long cpu(){return CPU.isCurrentThreadCpuTimeSupported()?CPU.getCurrentThreadCpuTime():-1;}
    private static long allocation(){return ALLOC!=null&&ALLOC.isThreadAllocatedMemorySupported()?ALLOC.getThreadAllocatedBytes(Thread.currentThread().threadId()):-1;}
    private static double ms(long a,long b){return (b-a)/1e6;}
    private static String sha(byte[] data)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));}
    private static byte[] random(int length){byte[] value=new byte[length];new SecureRandom().nextBytes(value);return value;}
    private static List<Mode> modes(){List<Mode> result=new ArrayList<>();for(var c:PayloadCipher.values())for(boolean gzip:new boolean[]{false,true})for(boolean signed:new boolean[]{false,true})result.add(new Mode(c,gzip,signed));return result;}
    public static void main(String[] args)throws Exception{
        Path index=Path.of(args[0]),out=Path.of(args[1]);String process=args[2];int seed=Integer.parseInt(args[3]),repetitions=Integer.parseInt(args[4]);
        if(repetitions<3)throw new IllegalArgumentException("At least three repeats");
        List<Input> inputs=new ArrayList<>();
        for(String line:Files.readAllLines(index).subList(1,Files.readAllLines(index).size())){
            String[] fields=line.split("\t",-1);if(fields.length!=5)throw new IllegalArgumentException("Bad input index");
            inputs.add(new Input(fields[0],fields[1],Path.of(fields[2]),Integer.parseInt(fields[3]),fields[4]));
        }
        Set<String> hashes=new HashSet<>();
        for(var input:inputs){byte[] bytes=Files.readAllBytes(input.path());if(bytes.length!=input.size()||!sha(bytes).equals(input.hash())||!hashes.add(input.hash()))throw new SecurityException("Input differs from locked corpus or duplicates another input");}
        if(CPU.isThreadCpuTimeSupported()&&!CPU.isThreadCpuTimeEnabled())CPU.setThreadCpuTimeEnabled(true);
        if(ALLOC!=null&&ALLOC.isThreadAllocatedMemorySupported()&&!ALLOC.isThreadAllocatedMemoryEnabled())ALLOC.setThreadAllocatedMemoryEnabled(true);
        Files.createDirectories(out);long keyStart=System.nanoTime();var alice=RsaKeyManager.generateKeyPair(2048);var bob=RsaKeyManager.generateKeyPair(2048);double keygen=ms(keyStart,System.nanoTime());
        Properties props=new Properties();props.setProperty("timestamp_utc",Instant.now().toString());props.setProperty("process",process);props.setProperty("order_seed",""+seed);props.setProperty("repetitions",""+repetitions);
        props.setProperty("payloads","Locked public corpus files, unchanged; no synthetic data; same bytes in every JVM");
        props.setProperty("raw_scope","JCA construction/init/AAD/doFinal; no RSA/signature/GZIP; session key/nonce generation excluded");
        props.setProperty("package_scope","pack incl session key/nonce and RSA-OAEP; separate PSS sign/verify; unpack incl OAEP/AEAD/optional GZIP");
        props.setProperty("excluded","file IO, input hashing, RSA keypair generation, correctness comparison");props.setProperty("warmup","8 whole-file operations per configuration using first published input; excluded");
        props.setProperty("rsa_keypair_generation_ms",""+keygen);props.setProperty("java",System.getProperty("java.runtime.version"));props.setProperty("os",System.getProperty("os.name")+" "+System.getProperty("os.version")+" "+System.getProperty("os.arch"));
        for(String transformation:List.of("AES/GCM/NoPadding","ChaCha20-Poly1305"))props.setProperty(transformation+"_provider",javax.crypto.Cipher.getInstance(transformation).getProvider().toString());
        try(var stream=Files.newOutputStream(out.resolve("config-"+process+".properties"))){props.store(stream,"Real corpus benchmark");}
        byte[] warm=Files.readAllBytes(inputs.get(0).path()),aad="DT002-CORPUS-AEAD".getBytes(StandardCharsets.US_ASCII);
        for(int i=0;i<8;i++)for(var mode:modes()){
            byte[] inner=SecurePackageEngine.pack(warm,"benchmark.bin",bob.getPublic(),mode.gzip(),mode.cipher());
            byte[] pkg=mode.signed()?SignedPackage.sign(inner,alice.getPrivate()):inner;
            if(!Arrays.equals(warm,SecurePackageEngine.unpack(mode.signed()?SignedPackage.verify(pkg,alice.getPublic()):pkg,bob.getPrivate()).getPlainData()))throw new SecurityException("Warmup failed");
            byte[] key=random(32),nonce=random(12);mode.cipher().decrypt(key,nonce,aad,mode.cipher().encrypt(key,nonce,aad,warm));
        }
        Collections.shuffle(inputs,new Random(seed));
        try(PrintWriter raw=new PrintWriter(Files.newBufferedWriter(out.resolve("primitive-"+process+".csv")));
            PrintWriter full=new PrintWriter(Files.newBufferedWriter(out.resolve("package-"+process+".csv")))){
            raw.println("Process,OrderSeed,Corpus,File,Size_Bytes,Algorithm,Run,Encrypt_ms,Decrypt_ms,CPU_ms,Allocated_Bytes,Correct,Input_SHA256");
            full.println("Process,OrderSeed,Corpus,File,Size_Bytes,Algorithm,GZIP,PSS,Run,Pack_ms,Sign_ms,Verify_ms,Unpack_ms,Send_ms,Receive_ms,CPU_ms,Allocated_Bytes,PackageSize_Bytes,Correct,Input_SHA256");
            for(var input:inputs){byte[] bytes=Files.readAllBytes(input.path());
                for(int repetition=1;repetition<=repetitions;repetition++){
                    List<PayloadCipher> ciphers=new ArrayList<>(List.of(PayloadCipher.values()));Collections.shuffle(ciphers,new Random(seed*1000003L+input.file().hashCode()+repetition));
                    for(var cipher:ciphers){byte[] key=random(32),nonce=random(12);long alloc0=allocation(),cpu0=cpu(),t0=System.nanoTime();
                        byte[] encrypted=cipher.encrypt(key,nonce,aad,bytes);long t1=System.nanoTime();byte[] restored=cipher.decrypt(key,nonce,aad,encrypted);long t2=System.nanoTime();long cpu1=cpu(),alloc1=allocation();
                        boolean correct=Arrays.equals(bytes,restored);if(!correct)throw new SecurityException("Raw roundtrip failed");
                        raw.printf(Locale.ROOT,"%s,%d,%s,%s,%d,%s,%d,%.6f,%.6f,%.6f,%d,%s,%s%n",process,seed,input.corpus(),input.file(),bytes.length,cipher.name(),repetition,ms(t0,t1),ms(t1,t2),cpu0<0?-1:ms(cpu0,cpu1),alloc0<0?-1:alloc1-alloc0,correct,input.hash());
                    }
                    List<Mode> order=modes();Collections.shuffle(order,new Random(seed*2000003L+input.file().hashCode()+repetition));
                    for(var mode:order){long alloc0=allocation(),cpu0=cpu(),t0=System.nanoTime();
                        byte[] inner=SecurePackageEngine.pack(bytes,"benchmark.bin",bob.getPublic(),mode.gzip(),mode.cipher());long t1=System.nanoTime();
                        byte[] pkg=mode.signed()?SignedPackage.sign(inner,alice.getPrivate()):inner;long t2=System.nanoTime();
                        byte[] verified=mode.signed()?SignedPackage.verify(pkg,alice.getPublic()):pkg;long t3=System.nanoTime();
                        byte[] restored=SecurePackageEngine.unpack(verified,bob.getPrivate()).getPlainData();long t4=System.nanoTime();long cpu1=cpu(),alloc1=allocation();
                        boolean correct=Arrays.equals(bytes,restored);if(!correct)throw new SecurityException("Package roundtrip failed");
                        double pack=ms(t0,t1),sign=mode.signed()?ms(t1,t2):0,verify=mode.signed()?ms(t2,t3):0,unpack=ms(t3,t4);
                        full.printf(Locale.ROOT,"%s,%d,%s,%s,%d,%s,%s,%s,%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%d,%d,%s,%s%n",process,seed,input.corpus(),input.file(),bytes.length,mode.cipher().name(),mode.gzip(),mode.signed(),repetition,pack,sign,verify,unpack,pack+sign,verify+unpack,cpu0<0?-1:ms(cpu0,cpu1),alloc0<0?-1:alloc1-alloc0,pkg.length,correct,input.hash());
                    }
                }
                raw.flush();full.flush();System.out.println(process+" completed "+input.corpus()+"/"+input.file());
            }
        }
    }
}
