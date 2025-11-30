package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import javax.annotation.Nonnull;

import com.google.common.collect.ImmutableSet;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import java.util.LinkedHashSet;
import java.util.Objects;

/**
 * cw-model
 * Stage 2: Complete this class
 */
public final class MyModelFactory implements Factory<Model> {
	public final class MyModel implements Model {
		private Board.GameState __state;
		private final LinkedHashSet<Observer> __observers;
		public MyModel(final Board.GameState state) {
			__state = state;
			__observers = new LinkedHashSet<>();
		}
		@Nonnull @Override public Board getCurrentBoard() {
			return __state;
		}
		@Override public void registerObserver(@Nonnull Observer observer) {
			if (!__observers.add(Objects.requireNonNull(observer))) {
				throw new IllegalArgumentException();
			}
		}
		@Override public void unregisterObserver(@Nonnull Observer observer) {
			if (!__observers.remove(Objects.requireNonNull(observer))) {
				throw new IllegalArgumentException();
			}

		}
		@Nonnull @Override public ImmutableSet<Observer> getObservers() {
			return ImmutableSet.copyOf(__observers);
		}
		@Override public void chooseMove(@Nonnull Move move) {
			__state = __state.advance(move);
			if (__state.getWinner().isEmpty()) {
				__observers.forEach(observer -> observer.onModelChanged(__state, Observer.Event.MOVE_MADE));
			}
			else {
				__observers.forEach(observer -> observer.onModelChanged(__state, Observer.Event.GAME_OVER));
			}
		}
	}
	@Nonnull @Override public Model build(GameSetup setup,
	                                      Player mrX,
	                                      ImmutableList<Player> detectives) {
		// TODO
		return new MyModel(new MyGameStateFactory().build(setup, mrX, detectives));
	}
}
