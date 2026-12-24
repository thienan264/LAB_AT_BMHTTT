package vn.edu.atbm.mssv1150080127.experiment;

import vn.edu.atbm.mssv1150080127.crypto.*;
import java.nio.file.*;
import java.io.*;
import java.security.*;
import java.util.*;

/** Controlled negative tests and nonce-misuse demonstration, never an attack on external systems. */
public final class CorpusSecurity {
    @FunctionalInterface private interface Operation { void run() throws Exception; }
    private static void check(PrintWriter w,String algorithm,String name,boolean expected,Operation operation)throws Exception{
        boolean accepted;String exception="none";
        try{operation.run();accepted=true;}catch(Exception e){accepted=false;exception=e.getClass().getSimpleName();}
        boolean pass=accepted==expected;w.printf("%s,%s,%s,%s,%s,%s%n",algorithm,name,expected?"accept":"reject",accepted?"accept":"reject",pass,exception);
        if(!pass)throw new SecurityException("Unexpected outcome: "+name);
    }
    public static void main(String[] args)throws Exception{
        List<String> entries=Files.readAllLines(Path.of(args[0]));
        byte[] input=Files.readAllBytes(Path.of(entries.get(1).split("\t")[2]));
        byte[] second=Files.readAllBytes(Path.of(entries.get(2).split("\t")[2]));
        var alice=RsaKeyManager.generateKeyPair(2048);var bob=RsaKeyManager.generateKeyPair(2048);var mallory=RsaKeyManager.generateKeyPair(2048);
        try(var w=new PrintWriter(Files.newBufferedWriter(Path.of(args[1])))){
            w.println("Algorithm,Case,Expected,Observed,Pass,Exception");
            for(var cipher:PayloadCipher.values()){
                String alg=cipher.name();byte[] inner=SecurePackageEngine.pack(input,"benchmark.bin",bob.getPublic(),false,cipher);
                byte[] signed=SignedPackage.sign(inner,alice.getPrivate());
                check(w,alg,"valid_signed_roundtrip",true,()->{if(!Arrays.equals(input,SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),bob.getPrivate()).getPlainData()))throw new SecurityException();});
                for(int offset:new int[]{0,4,8,264,278,inner.length-1}){byte[] damaged=inner.clone();damaged[offset]^=1;
                    check(w,alg,"inner_mutation_"+offset,false,()->SecurePackageEngine.unpack(damaged,bob.getPrivate()));}
                for(int offset:new int[]{0,4,8,50,signed.length-1}){byte[] damaged=signed.clone();damaged[offset]^=1;
                    check(w,alg,"signed_mutation_"+offset,false,()->SignedPackage.verify(damaged,alice.getPublic()));}
                check(w,alg,"truncated",false,()->SignedPackage.verify(Arrays.copyOf(signed,signed.length-1),alice.getPublic()));
                check(w,alg,"appended",false,()->SignedPackage.verify(Arrays.copyOf(signed,signed.length+1),alice.getPublic()));
                check(w,alg,"wrong_sender_key",false,()->SignedPackage.verify(signed,mallory.getPublic()));
                check(w,alg,"wrong_recipient_key",false,()->SecurePackageEngine.unpack(inner,mallory.getPrivate()));
                byte[] attacker=SecurePackageEngine.pack(second,"benchmark.bin",bob.getPublic(),false,cipher);
                check(w,alg,"unsigned_sender_impersonation_possible",true,()->SecurePackageEngine.unpack(attacker,bob.getPrivate()));
                check(w,alg,"signed_sender_impersonation_rejected",false,()->SignedPackage.verify(SignedPackage.sign(attacker,mallory.getPrivate()),alice.getPublic()));
                check(w,alg,"unsigned_downgrade",false,()->SignedPackage.verify(inner,alice.getPublic()));
                byte[] badTag=inner.clone();badTag[badTag.length-1]^=1;
                check(w,alg,"valid_signature_bad_aead",false,()->SecurePackageEngine.unpack(SignedPackage.verify(SignedPackage.sign(badTag,alice.getPrivate()),alice.getPublic()),bob.getPrivate()));
                byte[] switched=inner.clone();switched[4]=(byte)(cipher==PayloadCipher.AES_GCM?2:1);
                check(w,alg,"authenticated_algorithm_switch",false,()->SecurePackageEngine.unpack(switched,bob.getPrivate()));
                check(w,alg,"replay_accepted_known_limit",true,()->{
                    SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),bob.getPrivate());
                    SecurePackageEngine.unpack(SignedPackage.verify(signed,alice.getPublic()),bob.getPrivate());});
                // Deliberately violate the nonce rule using temporary laboratory keys only.
                // Same stream key+nonce reveals XOR of plaintexts; this is a known limitation, not a pass claim for protection.
                byte[] key=new byte[32],nonce=new byte[12];new SecureRandom().nextBytes(key);new SecureRandom().nextBytes(nonce);
                int length=Math.min(128,Math.min(input.length,second.length));byte[] a=Arrays.copyOf(input,length),b=Arrays.copyOf(second,length);
                byte[] ca=cipher.encrypt(key,nonce,new byte[0],a),cb=cipher.encrypt(key,nonce,new byte[0],b);
                check(w,alg,"reused_key_nonce_xor_leak_observed",true,()->{
                    for(int i=0;i<length;i++)if((byte)(ca[i]^cb[i])!=(byte)(a[i]^b[i]))throw new SecurityException("XOR observation differs");});
                check(w,alg,"bounded_decompression",false,()->GzipUtil.decompress(GzipUtil.compress(new byte[GzipUtil.MAX_DECOMPRESSED_BYTES+1])));
            }
        }
        System.out.println("Security outcomes recorded. Replay and deliberate key+nonce reuse remain limitations.");
    }
}
