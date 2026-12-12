package hop;
class LedgerCheck {
 public static void main(String[] args){
    int n=48;
    for(int i=0;i<48;i++)n=Ledger.change(n,true);
    if(n!=0)throw new AssertionError();
    try{Ledger.change(n,true);throw new AssertionError();}catch(IllegalStateException expected){}
    for(int i=0;i<1000;i++){
        n=Ledger.change(n,false);
        if(n!=1)throw new AssertionError();
        n=Ledger.change(n,true);
        if(n!=0)throw new AssertionError();
    }
    System.out.println("Supply depletion and 1000 refund/undo cycles passed");
 }
}
