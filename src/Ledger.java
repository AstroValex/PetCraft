package hop;
final class Ledger {
    static int change(int available, boolean placing){
        if (available<0 || (placing && available==0))throw new IllegalStateException("Insufficient supplies");
        return Math.addExact(available,placing?-1:1);
    }
}
