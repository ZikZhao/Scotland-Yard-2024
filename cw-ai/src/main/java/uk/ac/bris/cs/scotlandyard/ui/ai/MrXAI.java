package uk.ac.bris.cs.scotlandyard.ui.ai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.lang.Math;
import javax.annotation.Nonnull;

import com.google.common.collect.ImmutableSet;
import com.google.common.graph.ImmutableValueGraph;
import com.google.common.io.Resources;
import io.atlassian.fugue.Pair;
import uk.ac.bris.cs.scotlandyard.model.*;

import static uk.ac.bris.cs.scotlandyard.model.ScotlandYard.readGraph;

public class MrXAI implements Ai {

	// helper class used to return MiniMax decision
	private static class Choice {
		int _dest;
		double _score;
		Choice(int dest, double score) {
			_dest = dest;
			_score = score;
		}
	}

	static final int[] distanceMap = new int[200 * 200];
	static final int[][] adjacentNodesMap = new int[200][];
	static private final int max_depth = 3;
	static Move.FunctionalVisitor<Integer> dest_getter = new Move.FunctionalVisitor<>(
		single_move -> single_move.destination,
		double_move -> double_move.destination2);

	@Nonnull @Override public String name() {
		return "AI for Mr.X";
	}

	@Override
	public void onStart() {

		// read graph
		ImmutableValueGraph<Integer, ImmutableSet<ScotlandYard.Transport>> graph;
		try {
			graph = readGraph(Resources.toString(Resources.getResource(
					"graph.txt"),
				StandardCharsets.UTF_8));
		}
		catch (IOException e) {
			throw new RuntimeException(e);
		}

		// create adjacent nodes mapping
		for (int node = 1; node != 200; node++) {
			adjacentNodesMap[node] = graph.adjacentNodes(node).stream()
				.mapToInt(Integer::intValue).toArray();
		}

		// create source-dest pair to distance mapping
		boolean[] added = new boolean[200];
		for (int node = 1; node != 200; node++) {
			boolean flag = false; // whether distance to all nodes are evaluated
			Arrays.fill(added, false);
			added[node] = true;
			int distance = 0;
			int[] current_locations = new int[] { node }; // locations with distance to node equals to the variable distance
			while (!flag) {
				distance++;
				int[] next_locations = Arrays.stream(current_locations)
					.flatMap(location -> Arrays.stream(adjacentNodesMap[location])
						.filter(next_location -> !added[next_location])).toArray();
				for (int next_location : next_locations) {
					added[next_location] = true;
					distanceMap[node * 200 + next_location] = distance;
				}
				current_locations = next_locations;
				flag = next_locations.length == 0;
			}
		}
	}

	@Nonnull @Override
	public Move pickMove(
		@Nonnull Board board,
		Pair<Long, TimeUnit> timeoutPair) {

		Choice result = MiniMax(board);
		if (Double.isInfinite(result._score)) {
			// every try leads to defeat
			return backupPickMove(board);
		}
		else {
			// confirm move, call backupPickMove if move is not available
			Optional<Move> best_move = board.getAvailableMoves().stream()
				.filter(move -> Objects.equals(move.accept(dest_getter), result._dest))
				.min(Comparator.comparingInt(move ->
					move.tickets().iterator().next() == ScotlandYard.Ticket.SECRET ? 1 : 0)); // prefer not using SECRET ticket
			return best_move.orElseGet(() -> backupPickMove(board));
		}
	}

	// initial call to MiniMax function
	static private Choice MiniMax(Board board) {
		return MiniMax(
			new SimplifiedGameState(board),
			Double.NEGATIVE_INFINITY,
			Double.POSITIVE_INFINITY,
			0);
	}

	// implementation of MiniMax algorithm
	static private Choice MiniMax(
		SimplifiedGameState state,
		double alpha,
		double beta,
		int depth) {

		if (state.hasLost()) {
			// game over, score is negative infinity
			return new Choice(0, Double.NEGATIVE_INFINITY);
		}
		else {
			// game not over, get role for next move
			Piece piece = state.getCurrentRole();
			if (piece.isMrX()) {
				if (depth == max_depth) {
					return new Choice(0, state._score);
				}
				// max layer
				return Max(state, alpha, beta, depth);
			}
			else {
				// min layer
				return Min(state, alpha, beta, depth);
			}
		}
	}

	// max layer
	static private Choice Max(
		SimplifiedGameState state,
		double alpha,
		double beta,
		int depth) {

		// find move with the highest score
		Choice best = new Choice(0, Double.NEGATIVE_INFINITY);
		int[] adjacent_nodes = state.getOrderedAdjacentNodes(Piece.MrX.MRX);
		for (int index = 0; index != Math.min(adjacent_nodes.length, 3); index++) { // only consider best three nodes
			int dest = adjacent_nodes[index];
			Choice result = MiniMax(state.advance(Piece.MrX.MRX, dest), alpha, beta, depth + 1);
			alpha = Math.max(alpha, result._score); // update boundaries from returned value
			if (alpha >= beta) {
				return new Choice(dest, result._score);
			}
			else if (result._score >= best._score) {
				best = new Choice(dest, result._score);
			}
		}
		return best;
	}

	// min layer
	static private Choice Min(
		SimplifiedGameState state,
		double alpha,
		double beta,
		int depth) {

		// find move with the lowest score
		Piece piece = state.getCurrentRole();
		Choice best = new Choice(0, Double.POSITIVE_INFINITY);
		int[] adjacent_nodes = state.getOrderedAdjacentNodes(piece);
		for (int index = 0; index != Math.min(adjacent_nodes.length, 3); index++) {
			int dest = adjacent_nodes[index];
			Choice result = MiniMax(state.advance(piece, dest), alpha, beta, depth);
			beta = Math.min(beta, result._score); // update boundaries by returned value
			if (alpha >= beta) {
				return new Choice(dest, result._score);
			}
			else if (result._score <= best._score){
				best = new Choice(dest, result._score);
			}
		}
		return best;
	}

	// called when best move is not available
	// or any move leads to defeat (target score is negative infinity)
	static Move backupPickMove(Board board) {
		SimplifiedGameState state = new SimplifiedGameState(board);
		return board.getAvailableMoves().stream()
			.reduce(((move1, move2) -> {
				double score1 = state.advance(Piece.MrX.MRX, move1.accept(dest_getter))._score;
				double score2 = state.advance(Piece.MrX.MRX, move2.accept(dest_getter))._score;
				return score1 > score2 ? move1 : move2; }))
			.get();
	}
}