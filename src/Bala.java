import java.awt.*;

public class Bala {
	public int x, y;
	public int ancho = 20, alto = 20; // Tamaño aumentado
	public int velocidad = 10;

	public Bala(int x, int y) {
		this.x = x;
		this.y = y;
	}

	public void mover() {
		y -= velocidad;
	}

	public Rectangle getRect() {
		return new Rectangle(x, y, ancho, alto);
	}

	public void dibujar(Graphics g) {
		g.fillRect(x, y, ancho, alto);
	}
}