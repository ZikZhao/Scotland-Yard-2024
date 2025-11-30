package uk.ac.bris.cs.scotlandyard.ui.ai;

import io.atlassian.fugue.Pair;
import uk.ac.bris.cs.scotlandyard.model.*;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

public class DetectiveAI implements Ai {

	static int last_mrX_location = 0; // MrX location last revealed
	static Random rand = new Random(); // for random move in first three rounds (MrX is hidden)

	@Nonnull @Override public String name() {
		return "AI for Detective";
	}

	@Nonnull @Override public Move pickMove(
		@Nonnull Board board,
		Pair<Long, TimeUnit> timeoutPair) {
		last_mrX_location = board.getMrXTravelLog().get(board.getMrXTravelLog().size() - 1)
			.location()
			.orElse(last_mrX_location);
		return directApproach(board);
	}

	private Move directApproach(Board board) {
		Piece piece = board.getAvailableMoves().asList().get(0).commencedBy();
		if (last_mrX_location != 0) {
			return board.getAvailableMoves().stream()
				.filter(move -> move.commencedBy() == piece)
				.reduce((move1, move2) -> (
					MrXAI.distanceMap[move1.accept(MrXAI.dest_getter) * 200 + last_mrX_location] <
						MrXAI.distanceMap[move2.accept(MrXAI.dest_getter) * 200 + last_mrX_location])
					? move1 : move2) // find move that approach MrX
				.get();
		}
		else {
			List<Move> moves = board.getAvailableMoves().stream()
				.filter(move -> move.commencedBy() == piece)
				.toList();
			return moves.get(rand.nextInt(moves.size()));
		}
	}
}
