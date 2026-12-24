package vn.edu.atbm.mssv1150080127.experiment;

import vn.edu.atbm.mssv1150080127.crypto.*;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.security.*;
import java.time.Instant;
import java.util.*;

/** Factorial experiment: GZIP x PSS. Inputs are repeatable; cryptographic randomness is never seeded. */
public final class FinalBenchmark {
    private record Mode(String name, boolean gzip, boolean signed) {}
    private static final List<Mode> MODES = List.of(new Mode("Baseline",false,false), new Mode("GZIP",true,false),
        new Mode("PSS",false,true), new Mode("GZIP_PSS",true,true));
    private static final java.lang.management.ThreadMXBean CPU = ManagementFactory.getThreadMXBean();
    private static final com.sun.management.ThreadMXBean ALLOCATION = CPU instanceof com.sun.management.ThreadMXBean b ? b : null;
    private static long cpu() { return CPU.isCurrentThreadCpuTimeSupported() ? CPU.getCurrentThreadCpuTime() : -1; }
    private static long allocated() { return ALLOCATION != null && ALLOCATION.isThreadAllocatedMemorySupported() ? ALLOCATION.getThreadAllocatedBytes(Thread.currentThread().threadId()) : -1; }
    private static String sha(byte[] b) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); }
    private static byte[] data(String family,int size,int seed) {
        byte[] data = new byte[size]; Random r = new Random(seed);
        if (family.equals("random-bytes")) r.nextBytes(data);
        else if (family.equals("letters")) for(int i=0;i<size;i++) data[i]=(byte)('A'+r.nextInt(26));
        else { byte[] line=("Public synthetic DT002 log; batch="+seed+"; Alice sends to Bob.\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            for(int i=0;i<size;i++) data[i]=line[i%line.length]; }
        return data;
    }
    public static void main(String[] args) throws Exception {
        Path output=Path.of(args[0]); String process=args[1]; int seed=Integer.parseInt(args[2]);
        int repetitions=args.length>3?Integer.parseInt(args[3]):10;
        if(repetitions<3) throw new IllegalArgumentException("At least 3 repetitions");
        Files.createDirectories(output);
        if (CPU.isThreadCpuTimeSupported() && !CPU.isThreadCpuTimeEnabled()) CPU.setThreadCpuTimeEnabled(true);
        if (ALLOCATION != null && ALLOCATION.isThreadAllocatedMemorySupported() && !ALLOCATION.isThreadAllocatedMemoryEnabled()) ALLOCATION.setThreadAllocatedMemoryEnabled(true);
        long keyStart=System.nanoTime(); var alice=RsaKeyManager.generateKeyPair(2048); var bob=RsaKeyManager.generateKeyPair(2048);
        double keyMs=(System.nanoTime()-keyStart)/1e6;
        var p=new Properties();p.setProperty("process",process);p.setProperty("input_seed", ""+seed);p.setProperty("repetitions", ""+repetitions);
        p.setProperty("timestamp_utc",Instant.now().toString());p.setProperty("java",System.getProperty("java.runtime.version"));
        p.setProperty("os",System.getProperty("os.name")+" "+System.getProperty("os.version")+" "+System.getProperty("os.arch"));
        p.setProperty("rsa_keypair_generation_ms", ""+keyMs);p.setProperty("warmup", "8 operations per mode, 100 KiB, excluded");
        p.setProperty("ordering", "Deterministic shuffled mode order per repetition; same input for all modes");
        p.setProperty("scope", "pack includes AES key/IV generation, OAEP and optional GZIP; sign and verify separate; unpack includes OAEP/GCM and optional decompression; no disk/network IO");
        p.setProperty("memory", "allocated bytes per measured thread operation (not retained heap or RSS); JVM process peak RSS measured separately by runner when available");
        p.setProperty("randomness", "Seed fixes input/order only; keys, IV, OAEP and PSS always use fresh cryptographic randomness");
        p.setProperty("aes_provider",javax.crypto.Cipher.getInstance("AES/GCM/NoPadding").getProvider().toString());
        p.setProperty("processors", ""+Runtime.getRuntime().availableProcessors());p.setProperty("max_heap_bytes", ""+Runtime.getRuntime().maxMemory());
        try(var out=Files.newOutputStream(output.resolve("config-"+process+".properties"))){p.store(out,"Final factorial experiment");}
        byte[] warm=data("random-bytes",102400,seed);
        for(int i=0;i<8;i++)for(var m:MODES){byte[] inner=SecurePackageEngine.pack(warm,"benchmark.bin",bob.getPublic(),m.gzip());
            byte[] pkg=m.signed()?SignedPackage.sign(inner,alice.getPrivate()):inner;
            byte[] verified=m.signed()?SignedPackage.verify(pkg,alice.getPublic()):pkg;
            if(!Arrays.equals(warm,SecurePackageEngine.unpack(verified,bob.getPrivate()).getPlainData()))throw new SecurityException("Warmup failed");}
        try(var csv=new PrintWriter(Files.newBufferedWriter(output.resolve("raw-"+process+".csv")))){
            csv.println("Process,Seed,Dataset,Size_Bytes,Mode,Run,Pack_ms,Sign_ms,Verify_ms,Unpack_ms,Send_ms,Receive_ms,CPU_ms,Allocated_Bytes,PackageSize_Bytes,Overhead_Bytes,Correct,Input_SHA256");
            for(String family:List.of("letters","random-bytes","repeated-text"))for(int size:new int[]{1024,102400,1048576,10485760}){
                byte[] input=data(family,size,seed);String digest=sha(input);
                for(int run=1;run<=repetitions;run++){
                    var order=new ArrayList<>(MODES);Collections.shuffle(order,new Random(seed*1000003L+size+run));
                    for(var m:order){
                        long alloc0=allocated(),cpu0=cpu(),t0=System.nanoTime();
                        byte[] inner=SecurePackageEngine.pack(input,"benchmark.bin",bob.getPublic(),m.gzip());long t1=System.nanoTime();
                        byte[] pkg=m.signed()?SignedPackage.sign(inner,alice.getPrivate()):inner;long t2=System.nanoTime();
                        byte[] verified=m.signed()?SignedPackage.verify(pkg,alice.getPublic()):pkg;long t3=System.nanoTime();
                        byte[] plain=SecurePackageEngine.unpack(verified,bob.getPrivate()).getPlainData();long t4=System.nanoTime();
                        long cpu1=cpu(),alloc1=allocated(); boolean correct=Arrays.equals(input,plain);
                        // Unsigned configurations have no sign/verify operation, so report exact zero for those stages.
                        double sign=m.signed()?(t2-t1)/1e6:0, verify=m.signed()?(t3-t2)/1e6:0;
                        double pack=(t1-t0)/1e6,unpack=(t4-t3)/1e6;
                        csv.printf(Locale.ROOT,"%s,%d,%s,%d,%s,%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%d,%d,%d,%s,%s%n",
                            process,seed,family,size,m.name(),run,pack,sign,verify,unpack,pack+sign,verify+unpack,
                            cpu0<0?-1:(cpu1-cpu0)/1e6,alloc0<0?-1:alloc1-alloc0,pkg.length,pkg.length-size,correct,digest);
                        if(!correct)throw new SecurityException("Roundtrip failed");
                    }
                }
                csv.flush();System.out.println(process+" "+family+" "+size+" completed");
            }
        }
        security(output.resolve("security-"+process+".csv"),alice,bob);
    }
    @FunctionalInterface private interface Attempt { void run() throws Exception; }
    private static void outcome(PrintWriter csv,String name,boolean expectAccept,Attempt op)throws Exception{
        boolean accepted;String error="none";try{op.run();accepted=true;}catch(Exception e){accepted=false;error=e.getClass().getSimpleName();}
        boolean pass=accepted==expectAccept;
        csv.printf("%s,%s,%s,%s,%s%n",name,expectAccept?"accept":"reject",accepted?"accept":"reject",pass,error);
        if(!pass)throw new SecurityException("Unexpected security result: "+name);
    }
    private static void security(Path path,KeyPair alice,KeyPair bob)throws Exception{
        var mallory=RsaKeyManager.generateKeyPair(2048);byte[] input="public security test".getBytes();
        byte[] inner=SecurePackageEngine.pack(input,"test.txt",bob.getPublic(),false),signed=SignedPackage.sign(inner,alice.getPrivate());
        try(var csv=new PrintWriter(Files.newBufferedWriter(path))){
            csv.println("Case,Expected,Observed,Pass,Exception");
            outcome(csv,"valid_signed",true,()->SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),bob.getPrivate()));
            for(int pos:new int[]{0,4,8,50,signed.length-257,signed.length-1}){byte[] changed=signed.clone();changed[pos]^=1;
                outcome(csv,"signed_flip_"+pos,false,()->SignedPackage.verify(changed,alice.getPublic()));}
            outcome(csv,"truncated_signed",false,()->SignedPackage.verify(Arrays.copyOf(signed,signed.length-1),alice.getPublic()));
            outcome(csv,"appended_signed",false,()->SignedPackage.verify(Arrays.copyOf(signed,signed.length+1),alice.getPublic()));
            outcome(csv,"wrong_sender_public_key",false,()->SignedPackage.verify(signed,mallory.getPublic()));
            outcome(csv,"wrong_recipient_private_key",false,()->SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),mallory.getPrivate()));
            outcome(csv,"unsigned_downgrade",false,()->SignedPackage.verify(inner,alice.getPublic()));
            byte[] attacker=SecurePackageEngine.pack("attacker chosen content".getBytes(),"test.txt",bob.getPublic(),false);
            outcome(csv,"unsigned_sender_impersonation_possible",true,()->SecurePackageEngine.unpack(attacker,bob.getPrivate()));
            outcome(csv,"signed_sender_impersonation_rejected",false,()->SignedPackage.verify(SignedPackage.sign(attacker,mallory.getPrivate()),alice.getPublic()));
            for(int pos:new int[]{5,8,264,278,inner.length-1}){byte[] changed=inner.clone();changed[pos]^=1;
                outcome(csv,"inner_flip_"+pos,false,()->SecurePackageEngine.unpack(changed,bob.getPrivate()));}
            byte[] badInner=inner.clone();badInner[badInner.length-1]^=1;
            outcome(csv,"valid_signature_invalid_gcm",false,()->SecurePackageEngine.unpack(SignedPackage.verify(SignedPackage.sign(badInner,alice.getPrivate()),alice.getPublic()),bob.getPrivate()));
            outcome(csv,"replay_accepted_known_limitation",true,()->{
                SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),bob.getPrivate());
                SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),bob.getPrivate());});
            outcome(csv,"bounded_decompression",false,()->GzipUtil.decompress(GzipUtil.compress(new byte[GzipUtil.MAX_DECOMPRESSED_BYTES+1])));
        }
    }
}
