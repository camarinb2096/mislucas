# Class diagrams

These diagrams document the implementation on `develop` after T25. They show principal classes and selected operations. See the source for complete signatures and enum values.

## Game model

```mermaid
classDiagram
    class Game {
        -Scenario scenario
        -Goal goal
        -int week
        -GamePhase phase
        +allocateAllowance(Money, Money, Money)
        +collectInstallments() Money
        +chargeFixedExpense() MandatoryPayment
        +revealCard() Card
        +decideWant(boolean) boolean
        +payMandatoryCard() MandatoryPayment
        +allocateOpportunity(Money, Money, Money)
        +financeShortfall(CreditPlan) Debt
        +finishWeek()
        +result() GameResult
    }
    class GameParameters {
        +WEEKS_PER_GAME int
    }
    class Scenario {
        <<enumeration>>
        TIGHT
        MEDIUM
        COMFORTABLE
        +getWeeklyAllowance() int
        +getGoalPrice(Goal) int
    }
    class Goal {
        <<enumeration>>
        HEADPHONES
        SNEAKERS
        CLASS_TRIP
        +getPrice(Scenario) int
    }
    class GamePhase {
        <<enumeration>>
        AWAITING_ALLOCATION
        AWAITING_INSTALLMENTS
        AWAITING_FIXED_EXPENSE
        AWAITING_FINANCING
        AWAITING_CARD
        AWAITING_WANT_DECISION
        AWAITING_MANDATORY_PAYMENT
        AWAITING_OPPORTUNITY_ALLOCATION
        AWAITING_WEEK_END
        FINISHED
    }
    class Jar {
        -JarType type
        -Money balance
        +deposit(Money)
        +withdraw(Money)
        +balance() Money
    }
    class JarType {
        <<enumeration>>
        SPENDING
        GOAL
        CUSHION
    }
    class Money {
        <<record>>
        +int pesos
    }
    class Card {
        -CardKind kind
        -int amount
        +getType() CardType
        +getAmount() int
    }
    class CardKind {
        <<enumeration>>
        WANT_1
        WANT_2
        WANT_3
        NEED
        EMERGENCY_1
        EMERGENCY_2
        OPPORTUNITY
        QUIET_WEEK
    }
    class CardType {
        <<enumeration>>
        WANT
        NEED
        EMERGENCY
        OPPORTUNITY
        QUIET_WEEK
    }
    class NormalDeck {
        +cardsFor(Scenario) List~Card~
        +shuffledCardsFor(Scenario) List~Card~
    }
    class IncomeAllocation {
        +apply(Money, Money, Money, Money)
    }
    class ExpensePayment {
        +payNeed(Money) MandatoryPayment
        +payEmergency(Money) MandatoryPayment
        +tryPayWant(Money) boolean
    }
    class CreditAccount {
        +finance(int, Money, CreditPlan) Debt
        +collectDueInstallments(int) Money
        +settleFromGoal() Money
        +outstandingBalance() Money
    }
    class Debt {
        +principal() Money
        +interest() Money
        +installments() List~Installment~
    }
    class Installment {
        +dueWeek() int
        +amount() Money
        +remaining() Money
    }
    class CreditPlan {
        <<enumeration>>
        ONE_INSTALLMENT
        TWO_INSTALLMENTS
    }
    class MandatoryPayment {
        <<record>>
        +Money shortfall
        +Money paidFromGoal
    }
    class ReturnCredit {
        +apply(int)
        +total() Money
    }
    class GameOutcome {
        +calculate(Scenario, Goal, Money, Money, Money, Money, long, boolean) GameResult$
    }
    class GameResult {
        <<record>>
        +Money spending
        +Money goal
        +Money cushion
        +int remainingDebtPesos
        +long netBalancePesos
        +boolean goalMet
        +boolean victory
        +int stars
        +BigDecimal savingsPercentage
    }
    Game ..> GameParameters : game duration
    CreditAccount ..> GameParameters : valid weeks
    ExpensePayment ..> GameParameters : valid weeks
    ReturnCredit ..> GameParameters : valid weeks
    Game --> Scenario : selected
    Game --> Goal : selected
    Game --> GamePhase : current
    Game *-- "3" Jar : owns
    Game o-- "0..8" Card : remaining deck
    Game --> IncomeAllocation : delegates
    Game --> ExpensePayment : delegates
    Game --> CreditAccount : owns
    Game --> ReturnCredit : delegates
    Game ..> GameOutcome : calculates
    Game --> "0..1" GameResult : final result
    Scenario --> Goal : goal prices
    Scenario --> CardKind : card amounts
    Goal ..> Scenario : price
    Jar --> JarType
    Jar --> Money
    Card --> CardKind
    CardKind --> CardType
    NormalDeck ..> Card : creates
    IncomeAllocation --> Jar
    ExpensePayment --> Jar
    ExpensePayment ..> MandatoryPayment : returns
    CreditAccount --> ExpensePayment
    CreditAccount *-- "0..*" Debt
    Debt *-- "1..2" Installment
    Debt --> CreditPlan
    Debt --> Money
    Installment --> Money
    MandatoryPayment --> Money
    ReturnCredit --> Jar
    GameOutcome ..> GameResult : creates
    GameResult --> Money
```

The diagram includes the static outcome calculation.

## JavaFX views and controllers

```mermaid
classDiagram
    class MisLucasApp {
        -ScreenNavigator navigator
        +start(Stage)
        -showSetup()
        -showGame(Game)
        -showResult(Game)
    }
    class ScreenNavigator {
        -Scene scene
        +show(Parent)
    }
    class SetupView {
        +SetupView(SetupController)
    }
    class SetupController {
        +start(Scenario, Goal)
    }
    class WeeklyDashboardView {
        -Game game
        +refresh()
    }
    class IncomeAllocationView {
        +IncomeAllocationView(String, int, AllocationController, Runnable)
    }
    class AllocationController {
        +allocate(Money, Money, Money)
    }
    class WeeklyActionsController {
        +collectInstallments()
        +chargeFixedExpense()
        +revealCard()
        +decideWant(boolean)
        +payMandatoryCard()
        +finance(CreditPlan)
        +finishWeek()
    }
    class GameResultView {
        +GameResultView(Game, Runnable)
    }
    class ResultPresenter {
        +outcome() String
        +goalStatus() String
        +debt() String
        +stars() String
        +savings() String
    }
    class Game {
        <<model>>
    }
    class GameResult {
        <<record>>
    }
    class Application {
        <<JavaFX>>
    }
    class VBox {
        <<JavaFX>>
    }
    class BorderPane {
        <<JavaFX>>
    }
    class ScrollPane {
        <<JavaFX>>
    }
    Application <|-- MisLucasApp
    VBox <|-- SetupView
    VBox <|-- IncomeAllocationView
    BorderPane <|-- WeeklyDashboardView
    ScrollPane <|-- GameResultView
    MisLucasApp --> ScreenNavigator : navigates
    MisLucasApp ..> SetupView : creates
    MisLucasApp ..> WeeklyDashboardView : creates
    MisLucasApp ..> GameResultView : creates
    SetupView ..> SetupController : uses
    SetupController ..> Game : creates
    WeeklyDashboardView --> Game : active game
    WeeklyDashboardView --> AllocationController
    WeeklyDashboardView --> WeeklyActionsController
    WeeklyDashboardView ..> IncomeAllocationView : creates
    IncomeAllocationView --> AllocationController
    AllocationController --> Game : allocates income
    WeeklyActionsController --> Game : resolves actions
    GameResultView ..> ResultPresenter : creates
    GameResultView ..> Game : reads outcome
    ResultPresenter --> GameResult : formats
    ResultPresenter --> Goal : selected goal
    ResultPresenter --> Scenario : selected scenario
```

The dashboard receives callbacks for the final result and for returning to setup after the player confirms a restart. `Game` owns the game state and financial rules.
