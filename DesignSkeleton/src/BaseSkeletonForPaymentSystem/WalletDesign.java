package BaseSkeletonForPaymentSystem;


import lombok.Getter;

import java.math.BigDecimal;
import java.util.*;

public class WalletDesign {

    //Divided in 2 parts
    //1.Core wallet - debit, credit, internalFundTransfer only
    //2.WalletExternalTxnManager - AddMoneyToWalletFromBank, PayMerchantFromWallet, WindrowFromWalletToBank


    //Flow --> Add balance in wallet
    // User initiate a txn to add balance ->WalletExternalTxnManager -> Gateway->txn success-> Txn service, txnDB(ledger) --> Event trigger for wallet credit
    // --> Wallet check idempotency--> @Transactional(Wallet TXn ledger + update wallet balance)

    // Flow --> Debit flow in wallet
    // User initiate a txn to deduct money --> Event trigger for wallet debit
    // --> @Transactional( update wallet balance +  Wallet TXn ledger )

// ---------------- ENUMS ----------------

    enum TransactionType { ADD_MONEY, P2P_TRANSFER, MERCHANT_PAYMENT, BANK_WITHDRAWAL, REFUND}
    enum TransactionStatus {INITIATED, PROCESSING, SUCCESS, FAILED }

// ---------------- MODELS ----------------

    @Getter
    class Wallet {
        private final String walletId;
        private final String userId;
        private BigDecimal balance;

        public Wallet(String walletId, String userId) {
            this.walletId = walletId;
            this.userId = userId;
            this.balance = BigDecimal.ZERO;
        }
    }

    // ---------------- WALLET SERVICE ----------------

    interface IWalletService {

        void credit(String userId, BigDecimal amount);
        void debit(String userId, BigDecimal amount);
        BigDecimal getBalance(String userId);
        List<WalletTransactionDB> getHistory(String userId);
        //@tranactional same as bank transfer
        void transfer(String fromUser, String toUser, BigDecimal amount);
        //Debit from fromUser --> Credit to toUser

    }

    class WalletTransactionDB {
        String transactionId;
        String userId;
        String referenceId;
        TransactionType type;
        TransactionStatus status;
        BigDecimal amount;

        public WalletTransactionDB(String transactionId, String userId, String referenceId, TransactionType type, BigDecimal amount) {
            this.transactionId = transactionId;
            this.userId = userId;
            this.referenceId = referenceId;
            this.type = type;
            this.amount = amount;
            this.status = TransactionStatus.INITIATED;
        }
    }

// ---------------- REPOSITORIES ----------------

    interface IWalletRepository {
        Wallet findByUserId(String userId);
        void save(Wallet wallet);
    }

    interface IWalletTransactionRepository {
        void save(WalletTransactionDB transaction);
        WalletTransactionDB findById(String transactionId);
        List<WalletTransactionDB> findByUserId(String userId);
    }





// --------------------------------------wallet External Txn Manager ------------------------------------------------//





// ---------------- TS SERVICE ----------------

    interface ITxnService {
        String initiatePayment(String transactionId, BigDecimal amount);
        boolean verifyPayment(String paymentReference);
        // TS DB
    }






// ---------------- Wallet External TRANSACTION ORCHESTRATOR ----------------



    interface IWalletExTxnOrchestrator{
         String addMoney(String userId, BigDecimal amount);
         void transferWallet(String fromUser, String toUser, BigDecimal amount);
         String payMerchant(String userId, String merchantId, BigDecimal amount);
         String withdraw(String userId, String bankAccount, BigDecimal amount);
         // IWalletService walletService;
         // ITxnService paymentService;
         // IWalletExTxnRepository txnOrchestratorRepository;
    }


    interface IWalletExTxnRepository {
        void save(WalletExtTxnDb walletExtTxnDb);
    }

    static class WalletExtTxnDb{
        TransactionType type;
        TransactionStatus status;
        BigDecimal amount;
        String referenceId;

    }

    static class WalletExTxnOrchestrator implements IWalletExTxnOrchestrator{

        private IWalletService walletService;
        private ITxnService paymentService;
        private IWalletExTxnRepository txnOrchestratorRepository;

        public WalletExTxnOrchestrator(
                IWalletService walletService,
                ITxnService paymentService,
                IWalletExTxnRepository txnOrchestratorRepository) {

            this.walletService = walletService;
            this.paymentService = paymentService;
            this.txnOrchestratorRepository = txnOrchestratorRepository;
        }

        // Bank -> Wallet
        public String addMoney(String userId, BigDecimal amount) {

            //1.Create Txn
            String txnId = UUID.randomUUID().toString();
            WalletExtTxnDb txn = createTransaction( txnId, userId, TransactionType.ADD_MONEY, amount);
            txnOrchestratorRepository.save(txn);

            try {
                //2.do txn
                txn.status = TransactionStatus.PROCESSING;
                String paymentRef = paymentService.initiatePayment(txnId, amount);
                if (!paymentService.verifyPayment(paymentRef)) {
                    txn.status = TransactionStatus.FAILED;
                    return txnId;
                }

                //3.Credit only after verified payment success.
                walletService.credit(userId, amount);
                txn.status = TransactionStatus.SUCCESS;
            } catch (RuntimeException e) {
                txn.status = TransactionStatus.FAILED;
                throw e;
            }

            return txnId;
        }

        // Wallet A -> Wallet B
        public void transferWallet(String fromUser, String toUser, BigDecimal amount) {
            //directly call wallet service
            walletService.transfer(fromUser, toUser, amount);
        }

        // Wallet -> Merchant
        public String payMerchant(String userId, String merchantId, BigDecimal amount) {

            //Create entry
            String txnId = UUID.randomUUID().toString();
            WalletExtTxnDb txn = createTransaction(txnId, userId, TransactionType.MERCHANT_PAYMENT, amount);
            txnOrchestratorRepository.save(txn);

            try {
                txn.status = TransactionStatus.PROCESSING;
                walletService.debit(userId, amount);
                // Merchant payable would be recorded here.
                txn.referenceId = merchantId;
                txn.status = TransactionStatus.SUCCESS;
                //Payout at settlement time

            } catch (RuntimeException e) {
                txn.status = TransactionStatus.FAILED;
                throw e;
            }

            return txnId;
        }

        private WalletExtTxnDb createTransaction(String txnId, String userId, TransactionType transactionType, BigDecimal amount) {
            return new WalletExtTxnDb();
        }

        // Wallet -> Bank
        public String withdraw(String userId, String bankAccount, BigDecimal amount) {
            //Similar as merchant
            //rather than payout -- make txn at same time to Bank
            return "";
        }

        public BigDecimal getBalance(String userId) {
            return walletService.getBalance(userId);
        }
    }

// ---------------- MAIN ----------------

    public class WalletApplication {

        public static void main(String[] args) {

            IWalletRepository walletRepo = null ;
            IWalletTransactionRepository txnRepo = null ;
            IWalletService walletService = null;
            ITxnService paymentService = null;
            IWalletExTxnRepository txnOrchestratorRepository = null;

            WalletExTxnOrchestrator orchestrator = new WalletExTxnOrchestrator(walletService, paymentService, txnOrchestratorRepository);

            // Initial balances for demo
            walletService.credit("USER_A", new BigDecimal("5000"));

            // Wallet A -> Wallet B
            orchestrator.transferWallet("USER_A", "USER_B", new BigDecimal("500"));

            // Add money
            orchestrator.addMoney("USER_A", new BigDecimal("1000"));

            // Merchant payment
            orchestrator.payMerchant("USER_A", "MERCHANT_1", new BigDecimal("700"));

            // Withdrawal
            orchestrator.withdraw("USER_A", "BANK_ACCOUNT_1", new BigDecimal("500"));

            // Check balances
            System.out.println("User A: " + orchestrator.getBalance("USER_A"));

            System.out.println("User B: " + orchestrator.getBalance("USER_B"));
        }
    }


}

