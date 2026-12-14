package interfaz;

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.EventQueue;

import javax.swing.JFrame;
import javax.swing.JPanel;

import modelo.Sesion;

/**
 * Ventana principal. Usa un CardLayout con tres tarjetas:
 * registro → inicio de sesión → aplicación (menú y módulos).
 */
public class PaginaInicio {

	static final String REGISTRO = "registro";
	static final String LOGIN = "login";
	static final String APP = "app";

	private JFrame frame;
	private final CardLayout tarjetas = new CardLayout();
	private final JPanel contenido = new JPanel(tarjetas);
	private PanelLogin panelLogin;
	private PanelPrincipal panelPrincipal;

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					PaginaInicio window = new PaginaInicio();
					window.frame.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	/**
	 * Create the application.
	 */
	public PaginaInicio() {
		initialize();
	}

	/**
	 * Initialize the contents of the frame.
	 */
	private void initialize() {
		frame = new JFrame("DecaSport · Gestión comercial");
		frame.setMinimumSize(new Dimension(1000, 680));
		frame.setSize(1180, 760);
		frame.setLocationRelativeTo(null);
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		panelLogin = new PanelLogin(this);
		panelPrincipal = new PanelPrincipal(this);
		contenido.add(new PanelRegistro(this), REGISTRO);
		contenido.add(panelLogin, LOGIN);
		contenido.add(panelPrincipal, APP);
		frame.setContentPane(contenido);

		mostrarRegistro();
	}

	void mostrarRegistro() {
		tarjetas.show(contenido, REGISTRO);
	}

	void mostrarLogin(String usuario, String aviso) {
		panelLogin.preparar(usuario, aviso);
		tarjetas.show(contenido, LOGIN);
	}

	void entrar() {
		panelPrincipal.alEntrar();
		tarjetas.show(contenido, APP);
	}

	void cerrarSesion() {
		String usuario = Sesion.getUsername();
		Sesion.cerrar();
		mostrarLogin(usuario, null);
	}
}
