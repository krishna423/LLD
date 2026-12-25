package BaseSkeletonForGamingBoard;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public class TicTocToeGamingBoard {
    enum Symbol { X, O, EMPTY }

    enum GameStatus {IN_PROGRESS, X_WON, O_WON, DRAW}


    interface IBoard {
        boolean isCellEmpty(int row, int col);
        void move(Move move);
        Symbol getCell(int row, int col);
        boolean isFull();
        void display();
        //Symbol[][] grid
        //MoveValidator
        //WinningStrategy
    }

    interface MoveValidator {
        boolean isValidMove(IBoard iBoard, Move move);
    }

    interface WinningStrategy {
        GameStatus checkWinner(IBoard iBoard, Symbol symbol);
    }

     interface ITicTacToeGame {

         //IBoard iBoard;
         //List<Player> players;
         //int currentPlayerIndex;
         //MoveValidator moveValidator;
         //WinningStrategy winningStrategy;
         //GameStatus status;
         //startGame()
         //nextMove()
     }


    @Getter
    @AllArgsConstructor
    static class Player {
        private String id;
        private String name;
        private Symbol symbol;


    }

    @Getter
    @AllArgsConstructor
    static class Move {
        private Player player;
        private int row;
        private int col;
    }



    //---------------------------------Classess-------------------------------------------
    static class TicTacToeIBoard implements IBoard {
        // Initialize all cells to EMPTY
        private final Symbol[][] grid = new Symbol[3][3];

        @Override
        public boolean isCellEmpty(int row, int col) {
            return false;
        }

        @Override
        public void move(Move move) {

        }


        @Override
        public Symbol getCell(int row, int col) {
            return null;
        }

        @Override
        public boolean isFull() {
            return false;
        }

        @Override
        public void display() {

        }
        // Implement board interface functions
    }

    static class TicTacToeMoveValidator implements MoveValidator {

        public boolean isValidMove(IBoard iBoard, Move move) {
            // Check row and column boundaries
            // Check whether cell is empty
            return true;
        }
    }

    static class TicTacToeWinningStrategy implements WinningStrategy {

        public GameStatus checkWinner(IBoard iBoard, Symbol symbol) {
            // Check 3 rows
            // Check 3 columns
            // Check 2 diagonals
            return GameStatus.IN_PROGRESS;
        }
    }



    //---------------------------Driver class/ orchestrator -----------------------------------------------

     static class TicTacToeGame {

        private IBoard iBoard;
        private List<Player> players;
        private int currentPlayerIndex;
        private MoveValidator moveValidator;
        private WinningStrategy winningStrategy;
        private GameStatus status;


        public void start() {

            // 1. Initialize board
            this.iBoard = new TicTacToeIBoard();

            // 2. Initialize players
            Player player1 = new Player("1", "Player 1", Symbol.X);
            Player player2 = new Player("2", "Player 2", Symbol.O);

            this.players = new ArrayList<>();
            players.add(player1);
            players.add(player2);

            // 3. Initialize move validator
            this.moveValidator = new TicTacToeMoveValidator();

            // 4. Initialize winning strategy
            this.winningStrategy = new TicTacToeWinningStrategy();

            // 5. Initialize game state
            this.currentPlayerIndex = 0;
            this.status = GameStatus.IN_PROGRESS;

            System.out.println("Tic-Tac-Toe game started!");


        }

        public void makeMove(Move move) {

            if (status != GameStatus.IN_PROGRESS) {
                throw new IllegalStateException("Game is not active");
            }

            Player currentPlayer = players.get(currentPlayerIndex);

            // 1. Validate player turn
            if (!currentPlayer.getId().equals(move.getPlayer().getId())) {
                throw new IllegalArgumentException("Not your turn");
            }

            // 2. Validate move
            if (!moveValidator.isValidMove(iBoard, move)) {
                throw new IllegalArgumentException("Invalid move");
            }

            // 3. Execute move
            iBoard.move(move);

            // 4. Check winner
            status = winningStrategy.checkWinner(iBoard, currentPlayer.getSymbol());

            // 5. Check draw
            if (status == GameStatus.IN_PROGRESS && iBoard.isFull()) {
                status = GameStatus.DRAW;
            }

            // 6. Switch turn if game continues
            if (status == GameStatus.IN_PROGRESS) {
                currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            }
        }
    }
}





