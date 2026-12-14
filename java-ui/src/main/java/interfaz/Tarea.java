package interfaz;

import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/**
 * Ejecuta una llamada a la API fuera del hilo de Swing para que la ventana no se
 * congele, y vuelve al hilo de Swing con el resultado o mostrando el error.
 */
public final class Tarea {

	private Tarea() {
	}

	public static <T> void ejecutar(Component padre, Callable<T> trabajo, Consumer<T> alTerminar) {
		new SwingWorker<T, Void>() {
			@Override
			protected T doInBackground() throws Exception {
				return trabajo.call();
			}

			@Override
			protected void done() {
				try {
					alTerminar.accept(get());
				} catch (ExecutionException e) {
					Throwable causa = e.getCause() != null ? e.getCause() : e;
					JOptionPane.showMessageDialog(padre, causa.getMessage(), "DecaSport", JOptionPane.ERROR_MESSAGE);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
		}.execute();
	}
}
