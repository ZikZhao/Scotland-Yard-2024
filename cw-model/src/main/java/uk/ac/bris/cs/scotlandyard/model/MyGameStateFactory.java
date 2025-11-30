package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import javax.annotation.Nonnull;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import java.util.*;
import java.util.stream.Collectors;

/**
 * cw-model
 * Stage 1: Complete this class
 */
public final class MyGameStateFactory implements Factory<GameState> {

	private final class MyGameState implements GameState {

		private final GameSetup __setup;
		private final ImmutableSet<Piece> __remaining;
		private final Player __mrX;
		private ImmutableList<Player> __detectives;
		private final ImmutableList<LogEntry> __log;
		private final ImmutableSet<Move> __moves;
		private final ImmutableSet<Piece> __winner;
		private static final Move.FunctionalVisitor<ScotlandYard.Ticket> ticket1_getter = new Move.FunctionalVisitor<>(
			single_move -> single_move.ticket,
			double_move -> double_move.ticket1 // unused
		);
		private static final Move.FunctionalVisitor<Integer> dest_getter = new Move.FunctionalVisitor<>(
			single_move -> single_move.destination,
			double_move -> double_move.destination2
		);

		private MyGameState(
				final GameSetup setup,
				final ImmutableSet<Piece> remaining,
				final ImmutableList<LogEntry> log,
				final Player mrX,
				final ImmutableList<Player> detectives,
				final ImmutableSet<Piece> winner) {
			__setup = Objects.requireNonNull(setup);
			__log = Objects.requireNonNull(log);
			__remaining = remaining;
			__mrX = mrX;
			__detectives = detectives;
			if (winner.isEmpty()) {
				// determine winners if conditions other than mrX is caught are satisfied
				if (__detectives.stream().allMatch(detective ->
					detective.tickets().values().stream().reduce(0, Integer::sum) == 0)) {
					// game is over, mrX wins (all detectives have no tickets)
					__winner = ImmutableSet.of(__mrX.piece());
					__moves = ImmutableSet.of();
					return;
				}
				// make available moves
				ImmutableSet.Builder<Move> builder = ImmutableSet.builder();
				if (__remaining.contains(__mrX.piece())) {
					builder.addAll(make_mrX_moves());
				}
				else {
					__detectives.stream()
						.filter(detective -> __remaining.contains(detective.piece()))
						.forEach(detective -> builder.addAll(make_single_moves(detective, detective.location(), detective.tickets())));
				}
				__moves = builder.build();
				if (__remaining.contains(__mrX.piece()) && __moves.isEmpty()) {
					// game is over, detectives wins (mrX used out tickets)
					__winner = __detectives.stream()
						.map(Player::piece).collect(ImmutableSet.toImmutableSet());
				}
				else {
					// game continues
					__winner = winner;
				}
			}
			else {
				// game is over, detectives win (mrX is caught)
				__winner = winner;
				__moves = ImmutableSet.of();
			}
		}

		@Nonnull @Override public GameSetup getSetup() {
			return __setup;
		}

		@Nonnull @Override public ImmutableList<LogEntry> getMrXTravelLog() {
			return __log;
		}

		@Nonnull @Override public ImmutableSet<Piece> getPlayers() {
			return ImmutableSet.<Piece>builder()
				.add(__mrX.piece())
				.addAll(__detectives.stream()
					.map(Player::piece)
					.toList())
				.build();
		}

		@Nonnull @Override public ImmutableSet<Move> getAvailableMoves() {
			return __moves;
		}

		@Nonnull @Override public ImmutableSet<Piece> getWinner() {
			return __winner;
		}

		@Nonnull @Override public Optional<Integer> getDetectiveLocation(Piece.Detective detective) {
			return __detectives.stream().filter(player -> player.piece() == detective)
				.findFirst()
				.map(Player::location);
		}

		@Nonnull @Override public Optional<TicketBoard> getPlayerTickets(Piece piece) {
			if (piece == __mrX.piece()) {
				return Optional.of(ticket -> __mrX.tickets().get(ticket));
			}
			else {
				return __detectives.stream()
					.filter(player -> player.piece() == piece)
					.findFirst()
					.map(player -> ticket -> player.tickets().get(ticket));
			}
		}

		@Nonnull @Override public GameState advance(Move move) {
			if (!__moves.contains(move)) {
				throw new IllegalArgumentException();
			}
			if (move.commencedBy() == __mrX.piece()) {
				// advance made by mrX
				return new MyGameState(
					__setup,
					__detectives.stream()
						.filter(detective -> detective.tickets().values().stream().reduce(0, Integer::sum) != 0) // filter out detectives with no tickets
						.map(Player::piece)
						.collect(ImmutableSet.toImmutableSet()),
					update_log(move),
					__mrX.at(move.accept(dest_getter))
						.use(move.tickets()),
					__detectives,
					ImmutableSet.of());
			}
			else {
				// advance made by one detective
				ImmutableSet<Piece> next_remaining = __remaining.stream()
					.filter(piece -> piece != move.commencedBy())
					.collect(ImmutableSet.toImmutableSet());
				if (next_remaining.isEmpty()) {
					// round of mrX
					next_remaining = ImmutableSet.of(__mrX.piece());
					if (__log.size() == __setup.moves.size()) {
						// game is over (no moves)
						return new MyGameState(
							__setup,
							next_remaining,
							__log,
							__mrX.give(move.tickets()),
							__detectives,
							ImmutableSet.of(__mrX.piece()));
					}
				}
				if (move.accept(dest_getter) == __mrX.location()) {
					// game is over (mrX is caught)
					return new MyGameState(
						__setup,
						ImmutableSet.of(),
						__log,
						__mrX.give(move.tickets()),
						__detectives,
						__detectives.stream()
							.map(Player::piece)
							.collect(ImmutableSet.toImmutableSet()));
				}
				else {
					// game is not over
					return new MyGameState(
						__setup,
						next_remaining,
						__log,
						__mrX.give(move.tickets()),
						__detectives.stream()
							.map(detective -> move.commencedBy() == detective.piece() ?
								detective.at(move.accept(dest_getter)).use(move.tickets()) : // deduct tickets
								detective)
							.collect(ImmutableList.toImmutableList()),
						ImmutableSet.of());
				}
			}
		}

		// helper function that make single move for specific player from given source with provided ticket lookup
		// secret moves are added if player is mrX
		private ImmutableSet<Move> make_single_moves(Player player, Integer source, ImmutableMap<ScotlandYard.Ticket, Integer> tickets) {
			LinkedHashSet<Move> moves = new LinkedHashSet<>();
			for (int dest : __setup.graph.adjacentNodes(source)) {
				if (__detectives.stream().anyMatch(detective -> detective.location() == dest)) {
					continue;
				}
				for (ScotlandYard.Transport transport : __setup.graph.edgeValueOrDefault(source, dest, ImmutableSet.of())) {
					if (tickets.get(transport.requiredTicket()) != 0) {
						moves.add(new Move.SingleMove(player.piece(), source, transport.requiredTicket(), dest));
					}
					if (player.isMrX() && tickets.get(ScotlandYard.Ticket.SECRET) != 0) {
						moves.add(new Move.SingleMove(player.piece(), source, ScotlandYard.Ticket.SECRET, dest));
					}
				}
			}
			return ImmutableSet.copyOf(moves);
		}

		// make mrX moves which considers double moves
		private ImmutableSet<Move> make_mrX_moves() {
			// calls make_single_moves for mrX
			// then filter out occupied locations
			LinkedHashSet<Move> first_moves = new LinkedHashSet<>(make_single_moves(__mrX, __mrX.location(), __mrX.tickets()).stream()
				.filter(move -> move.accept(dest_getter) != __mrX.location())
				.toList());
			ImmutableSet.Builder<Move> builder = ImmutableSet.builder();
			builder.addAll(first_moves);
			// then make double moves
			if (__mrX.has(ScotlandYard.Ticket.DOUBLE) && __setup.moves.size() > 1) {
				for (Move first_move : first_moves) {
					// remove one ticket for first step
					ScotlandYard.Ticket first_ticket = first_move.accept(ticket1_getter);
					LinkedHashMap<ScotlandYard.Ticket, Integer> deducted_tickets = new LinkedHashMap<>(__mrX.tickets());
					deducted_tickets.replace(first_ticket, deducted_tickets.get(first_ticket) - 1);
					// make second moves by call make_first_moves the second time for new location
					// then combine to DoubleMove instances
					builder.addAll(make_single_moves(__mrX, first_move.accept(new Move.FunctionalVisitor<>(
						single_move -> single_move.destination,
						double_move -> double_move.destination2
					)), ImmutableMap.copyOf(deducted_tickets)).stream()
						.map(second_move -> new Move.DoubleMove(__mrX.piece(), __mrX.location(),
							first_ticket, second_move.source(),
							second_move.accept(ticket1_getter), second_move.accept(dest_getter)))
						.collect(Collectors.toSet()));
				}
			}
			return builder.build();
		}

		private ImmutableList<LogEntry> update_log(Move move) {
			ImmutableList.Builder<LogEntry> log_builder = ImmutableList.<LogEntry>builder()
				.addAll(__log);
			boolean reveal1 = __setup.moves.get(__log.size());
			boolean reveal2 = __setup.moves.size() != __log.size() + 1 ? __setup.moves.get(__log.size() + 1) : false;
			return move.accept(new Move.FunctionalVisitor<>(
				single_move ->
					log_builder.add(reveal1 ?
						LogEntry.reveal(single_move.ticket, single_move.destination) : LogEntry.hidden(single_move.ticket))
				,
				double_move ->
					log_builder.add(reveal1 ?
						LogEntry.reveal(double_move.ticket1, double_move.destination1) : LogEntry.hidden(double_move.ticket1))
					.add(reveal2 ?
						LogEntry.reveal(double_move.ticket2, double_move.destination2) : LogEntry.hidden(double_move.ticket2))
			)).build();
		}
	}

	@Nonnull @Override public GameState build(
			GameSetup setup,
			Player mrX,
			ImmutableList<Player> detectives) {
		Objects.requireNonNull(mrX);
		Objects.requireNonNull(detectives);
		if (!mrX.isMrX() ||
			setup.moves.isEmpty() ||
			setup.graph.edges().isEmpty()) {
			throw new IllegalArgumentException();
		}
		else {
			HashSet<Piece> added_players = new HashSet<>(); // used to detect duplicate detectives
			added_players.add(mrX.piece()); // add mrX
			HashSet<Integer> added_locations = new HashSet<>(); // used to detect location overlaps
			for (Player single_detective : detectives) {
				if (single_detective == null) {
					throw new NullPointerException();
				}
				else if (!added_players.add(single_detective.piece()) ||
					!added_locations.add(single_detective.location()) ||
					single_detective.has(ScotlandYard.Ticket.SECRET) ||
					single_detective.has(ScotlandYard.Ticket.DOUBLE)
				) {
					throw new IllegalArgumentException();
				}
			}
			return new MyGameState(setup, ImmutableSet.of(mrX.piece()), ImmutableList.of(),
				mrX, detectives, ImmutableSet.of());
		}
	}

}
