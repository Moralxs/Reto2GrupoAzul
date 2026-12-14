package modelo;

/** Un artículo del carrito con su cantidad. */
public class LineaCarrito {

	private final int productoId;
	private final String sku;
	private final String nombre;
	private final double precio;
	private int cantidad;

	public LineaCarrito(int productoId, String sku, String nombre, double precio) {
		this.productoId = productoId;
		this.sku = sku;
		this.nombre = nombre;
		this.precio = precio;
	}

	void sumar(int unidades) {
		cantidad += unidades;
	}

	public int getProductoId() {
		return productoId;
	}

	public String getSku() {
		return sku;
	}

	public String getNombre() {
		return nombre;
	}

	public double getPrecio() {
		return precio;
	}

	public int getCantidad() {
		return cantidad;
	}

	public double getSubtotal() {
		return precio * cantidad;
	}
}
