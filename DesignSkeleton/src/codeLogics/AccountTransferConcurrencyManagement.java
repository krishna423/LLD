package codeLogics;

import java.math.BigDecimal;

public class AccountTransferConcurrencyManagement {

    public interface BankAccountRepository {

    //  SQL query: UPDATE Account SET balance = balance - 700 WHERE id = 101 AND balance >= 700;
    // Non-negative constraints : ALTER TABLE Account ADD CONSTRAINT chk_account_balance CHECK (balance >= 0);

        /* UPDATE Account a SET a.balance = a.balance - :amount
        WHERE a.id = :accountID AND a.balance >= :amount */
        int debit(Long accountId, BigDecimal amount);

        /* UPDATE Account a SET a.balance = a.balance + :amount
        WHERE a.id = :accountId */
        int credit(Long accountId,BigDecimal amount);
    }


    public class BankAccountService {

        BankAccountRepository bankAccountRepository;

        //@Transactional(rollbackFor = Exception.class)
        public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {

            // 2. Debit source account atomically
            int debitCount = bankAccountRepository.debit(fromAccountId, amount);

            if (debitCount == 0) {
                throw new RuntimeException("Insufficient balance or source account not found");
            }

            // 3. Credit destination account
            int creditCount = bankAccountRepository.credit(toAccountId, amount);

            if (creditCount == 0) {throw new RuntimeException("Destination account not found");}

            // 4. Both updates commit together when the transaction succeeds.
        }
    }

    /*

    ----Concern----------           - Recommended approach
    Concurrent debits           	- Conditional atomic UPDATE + DB non-negative constraints
    Debit succeeds, credit fails	- Single @Transactional boundary

     */

    //Flow --> Add balance in wallet
    // User initiate a txn to add balance -> Gateway->txn success-> Txn service, txnDB(ledger) --> Event trigger for wallet credit
    // --> Wallet check idempotency--> @Transactional(Wallet TXn ledger + update wallet balance)

    // Flow --> Debit flow in wallet
    // User initiate a txn to deduct money --> Event trigger for wallet debit
    // --> @Transactional( update wallet balance +  Wallet TXn ledger )
}
