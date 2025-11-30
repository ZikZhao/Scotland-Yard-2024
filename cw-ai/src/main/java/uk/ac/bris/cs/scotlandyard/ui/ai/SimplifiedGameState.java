package uk.ac.bris.cs.scotlandyard.ui.ai;

import uk.ac.bris.cs.scotlandyard.model.*;

import java.util.*;

public class SimplifiedGameState {

	private final Board __board;
	private final int __mrX_location;
	private final int[] __detective_locations;
	private final Piece[] __move_order;
	private final int __index;
	public final double _score;

	// these arrays are used in getOrderedAdjacentNodes
	// 13 is the highest number of adjacent nodes that a node has
	private static final int[] distances = new int[13];
	private static final double[] scores = new double[13];

	public SimplifiedGameState(Board board) {
		assert board.getAvailableMoves().stream().allMatch(move -> move.commencedBy().isMrX());
		__board = board;
		__mrX_location = board.getAvailableMoves().stream()
			.findFirst()
			.get()
			.source();
		__move_order = board.getPlayers().toArray(new Piece[0]);
		__index = Arrays.asList(__move_order).indexOf(Piece.MrX.MRX);
		__detective_locations = new int[] {
			board.getDetectiveLocation(Piece.Detective.RED).orElse(0),
			board.getDetectiveLocation(Piece.Detective.GREEN).orElse(0),
			board.getDetectiveLocation(Piece.Detective.BLUE).orElse(0),
			board.getDetectiveLocation(Piece.Detective.WHITE).orElse(0),
			board.getDetectiveLocation(Piece.Detective.YELLOW).orElse(0),
		};
		_score = evaluateScore();
	}

	private SimplifiedGameState(
		Board board,
		int mrX_location,
		int[] detective_locations,
		Piece[] move_order,
		int index) {

		__board = board;
		__mrX_location = mrX_location;
		__detective_locations = detective_locations;
		__move_order = move_order;
		__index = index;
		_score = evaluateScore();
	}

	// simulate advance in a not precise way to benefits efficiency
	public SimplifiedGameState advance(Piece piece, int dest) {
		assert __move_order[__index] == piece;
		if (piece.isMrX()) {
			// MrX
			return new SimplifiedGameState(__board, dest, __detective_locations,
				__move_order, (__index + 1) % __move_order.length);
		}
		else {
			// detectives
			int[] new_locations = Arrays.copyOf(__detective_locations, 5);
			switch ((Piece.Detective) piece) {
				case RED: new_locations[0] = dest; break;
				case GREEN: new_locations[1] = dest; break;
				case BLUE: new_locations[2] = dest; break;
				case WHITE: new_locations[3] = dest; break;
				case YELLOW: new_locations[4] = dest; break;
			}
			return new SimplifiedGameState(__board, __mrX_location, new_locations,
				__move_order, (__index + 1) % __move_order.length);
		}
	}

	// evaluate score
	private double evaluateScore() {
		double score = (double) -MrXAI.distanceMap[101 * 200 + __mrX_location] / 5;
		for (int location : __detective_locations) {
			score -= distanceScoringFunction(MrXAI.distanceMap[__mrX_location * 200 + location]);
		}
		return score;
	}

	// convert distance to score
	static private double distanceScoringFunction(double distance) {
		return Math.pow(1.0 / distance, 2);
	}

	// ends Minimax recursion if mrX has lost
	public boolean hasLost() {
		for (int location : __detective_locations) {
			if (location == __mrX_location) {
				return true;
			}
		}
		return false;
	}

	public Piece getCurrentRole() {
		return __move_order[__index];
	}

	public final int[] getOrderedAdjacentNodes(Piece piece) {
		if (piece.isMrX()) {
			int[] nodes = MrXAI.adjacentNodesMap[__mrX_location];
			// get score for each adjacent node
			for (int i = 0; i != nodes.length; i++) {
				scores[i] = advance(Piece.MrX.MRX, nodes[i])._score;
			}
			// reorder nodes by bubble sort
			// only the first three nodes are ordered
			for (int i = 0; i != Math.min(nodes.length, 3); i++) {
				for (int j = nodes.length - 1; j != i; j--) {
					if (scores[j - 1] < scores[j]) {
						int temp_node = nodes[j];
						double temp_score = scores[j];
						nodes[j] = nodes[j - 1];
						scores[j] = scores[j - 1];
						nodes[j - 1] = temp_node;
						scores[j - 1] = temp_score;
					}
				}
			}
			return nodes;
		}
		else {
			// detective
			int location = switch ((Piece.Detective) piece) {
				case RED -> __detective_locations[0];
				case GREEN -> __detective_locations[1];
				case BLUE -> __detective_locations[2];
				case WHITE -> __detective_locations[3];
				case YELLOW -> __detective_locations[4];
			};
			int[] nodes = MrXAI.adjacentNodesMap[location];
			// get distance to mrX for each adjacent node
			for (int i = 0; i != nodes.length; i++) {
				distances[i] = MrXAI.distanceMap[__mrX_location * 200 + nodes[i]];
			}
			// reorder nodes by bubble sort
			// only the first three nodes are ordered
			for (int i = 0; i != Math.min(nodes.length, 3); i++) {
				for (int j = nodes.length - 1; j != i; j--) {
					if (distances[j - 1] > distances[j]) {
						int temp_node = nodes[j];
						int temp_distance = distances[j];
						nodes[j] = nodes[j - 1];
						distances[j] = distances[j - 1];
						nodes[j - 1] = temp_node;
						distances[j - 1] = temp_distance;
					}
				}
			}
			// limit to three best moves
			return nodes;
		}
	}

}