# Scotland Yard - Java Board Game Engine & AI

> **2024 Object-Oriented Programming & Algorithms | Score: 82/100 🏅**

An advanced implementation of the "Scotland Yard" board game, demonstrating rigid software engineering principles, extensive use of **Design Patterns**, and a heuristic search-based **Artificial Intelligence**.

## 🧠 Project Highlights

### 1. Architectural Excellence (The "Model")
The core game engine is designed with strong encapsulation and extensibility in mind, strictly adhering to **SOLID principles**. It heavily utilizes Java's Type System and Functional Programming concepts to manage complex game states.
* **Design Patterns:** The implementation flexibly applies multiple patterns including **Factory**, **Visitor**, **Observer**, and **Iterator** to decouple game logic from state management.
* **Immutability:** Extensive use of `Guava`'s Immutable Collections to prevent side effects and ensure thread safety during AI simulation.
* **Streamed Operations:** Complex data processing pipelines are handled via Java Streams for readability and functional purity.

### 2. Strategic AI (The "Brain")
The project features a competitive AI (`MrXAI`) capable of evading multiple detectives through look-ahead planning.
* **Minimax with Alpha-Beta Pruning:** The AI predicts the game state up to **3 rounds** into the future, maximizing its escape chances while pruning irrelevant search branches to save computation time.
* **Heuristic Scoring Function:** Uses a custom mathematical evaluation based on the negative sum of squared reciprocal distances to detectives, plus a penalty for straying too far from the map center.
* **Performance Optimization:**
    * **Pre-computed Graphs:** BFS distances between all nodes are calculated once at startup to allow O(1) distance lookups.
    * **Simplified State:** Uses a lightweight `SimplifiedGameState` class during recursion to reduce memory overhead and speed up move simulation.

## 🛠 Tech Stack & Design

### Core Patterns Used
* **Factory Pattern:** Encapsulates the complex creation logic of `GameState` and `Model`.
* **Visitor Pattern:** Used in `Move.FunctionalVisitor` to cleanly separate operation logic (e.g., ticket counting, destination retrieval) from the `Move` class hierarchy (SingleMove vs. DoubleMove).
* **Observer Pattern:** Implements the event system allowing the UI to react to model changes (Moves made, Game Over) without tight coupling.

### AI Algorithm
The `MrXAI` class implements the decision-making process:
1.  **Search:** It builds a game tree of depth 3.
2.  **Evaluate:** Leaf nodes are scored based on safety (distance to detectives) and freedom of movement.
3.  **Optimize:** `SimplifiedGameState` strips away non-essential logic (like ticket validation for past moves) to maximize the number of nodes visited per second.

## 📂 Structure

* `cw-model`: Contains the game logic, board representation, and state management.
* `cw-ai`: Contains the intelligent agents (`MrXAI`, `DetectiveAI`) and pathfinding algorithms.

*Created by Zik | University of Bristol, 2024*