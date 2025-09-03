import java.awt.*;

public class Jugador {
	public int x, y;
	public int ancho = 80, alto = 60; // Tamaño aumentado
	public int velocidad = 6; // un poco más rápido para dificultad
	public int vidas = 3; // el jugador tiene 3 vidas

	public Jugador(int x, int y) {
		this.x = x;
		this.y = y;
	}

	public void moverIzquierda() {
		x -= velocidad;
		if (x < 0)
			x = 0;
	}

	public void moverDerecha() {
		x += velocidad;
		if (x + ancho > PanelJuego.ANCHO)
			x = PanelJuego.ANCHO - ancho;
	}

	public int getCentroX() {
		return x + ancho / 2;
	}

	public Rectangle getRect() {
		return new Rectangle(x + 10, y + 10, ancho - 20, alto - 15);
	}

	public void dibujar(Graphics g) {
		g.setColor(Color.CYAN);
		g.fillRect(x, y, ancho, alto);
		g.setColor(Color.BLUE);
		g.fillRect(x + 10, y - 8, 20, 8);
	}
}