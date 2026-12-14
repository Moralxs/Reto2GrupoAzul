package interfaz.modulos;

/** Una pantalla del menú. Se llama a alMostrar() cada vez que se abre, para recargar datos. */
public interface Modulo {

	String INICIO = "inicio";
	String AGENDA = "agenda";
	String PARTNERS = "partners";
	String PEDIDOS = "pedidos";
	String ENVIAR = "enviar";
	String ALTA = "alta";
	String GESTION = "gestion";
	String CATALOGO = "catalogo";

	void alMostrar();

	/** Permite a un módulo abrir otro (por ejemplo, Gestión → Alta). */
	interface Navegacion {
		void ir(String modulo);
	}
}
