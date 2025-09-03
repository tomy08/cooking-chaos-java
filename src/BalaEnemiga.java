import java.awt.*;

public class BalaEnemiga {
	public int x, y;
	public int ancho = 30, alto = 30; // Tamaño aumentado
	public int velocidad = 5;
	public boolean esDeShooter = false; // para saber si es de un shooter

	public BalaEnemiga(int x, int y) {
		this.x = x;
		this.y = y;
		this.esDeShooter = true; // por defecto es de shooter
	}
	
	public BalaEnemiga(int x, int y, boolean esDeShooter) {
		this.x = x;
		this.y = y;
		this.esDeShooter = esDeShooter;
	}

	public void mover() {
		y += velocidad;
	}

	public Rectangle getRect() {
		return new Rectangle(x, y, ancho, alto);
	}

	public void dibujar(Graphics g) {
		g.fillRect(x, y, ancho, alto);
	}
}