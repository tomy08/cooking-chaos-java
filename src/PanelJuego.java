import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javax.swing.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.*;

public class PanelJuego extends JPanel implements ActionListener, KeyListener, MouseListener {
	public static final int ANCHO = 800;
	public static final int ALTO = 600;

	// estados del juego
	private enum EstadoJuego {
		MENU_INICIO, JUGANDO, PAUSADO, GAME_OVER
	}
	
	private EstadoJuego estadoActual = EstadoJuego.MENU_INICIO;
	
	private Timer reloj;
	private Jugador jugador;
	private ArrayList<Bala> balas = new ArrayList<>();
	private ArrayList<Enemigo> enemigos = new ArrayList<>();
	private ArrayList<BalaEnemiga> balasEnemigas = new ArrayList<>();

    // imagenes
    private BufferedImage imgChef, imgSarten, imgRata, imgCliente;
    private BufferedImage imgBertolicioConPerro, imgBertolicioSinPerro, imgCanicheEnojado;
    private BufferedImage imgFondo, imgMenu;
	
    // sonidos
    private Clip clipInicio, clipJuego, clipGameOver, clipSarten;

    private Timer timer;
    
	
	// controles
	private boolean izq = false, der = false, espacio = false;
	
	// estado
	private int puntos = 0;
	private int nivel = 1;
	private boolean juegoTerminado = false;
	private Random rnd = new Random();

	// Control de disparo jugador
	private long ultimoDisparoJugador = 0;
	private final long COOLDOWN_JUGADOR = 500;

	// Control de kamikaze: solo 1 ataca a la vez
	private Enemigo kamikazeAtacante = null;
	private long proximoKamikazeTime = 0;
	
	// botones del menu
	private Rectangle btnIniciar = new Rectangle(ANCHO/2 - 100, 350, 200, 50);
	private Rectangle btnReiniciar = new Rectangle(ANCHO/2 - 150, 350, 120, 50);
	private Rectangle btnMenu = new Rectangle(ANCHO/2 + 30, 350, 120, 50);
	private Rectangle btnReanudar = new Rectangle(ANCHO/2 - 150, 250, 120, 50);
	private Rectangle btnSalir = new Rectangle(ANCHO/2 + 30, 250, 120, 50);

	public PanelJuego() {
		setPreferredSize(new Dimension(ANCHO, ALTO));
		setBackground(Color.BLACK);
		setFocusable(true);
		addKeyListener(this);
		addMouseListener(this);
		
		cargarImagenes();
		cargarSonidos();
		
		reloj = new Timer(16, this);
		reloj.start();
		
		// iniciar musica del menu
		reproducirSonido(clipInicio, true);
	}
	
	 private void cargarImagenes() {
	        try {
	            imgChef = ImageIO.read(getClass().getResource("/imagenes/chef.png"));
	            imgSarten = ImageIO.read(getClass().getResource("/imagenes/sarten.png"));
	            imgRata = ImageIO.read(getClass().getResource("/imagenes/rata.png"));
	            imgCliente = ImageIO.read(getClass().getResource("/imagenes/cliente.png"));
	            imgBertolicioConPerro = ImageIO.read(getClass().getResource("/imagenes/bertolicio_con_perro.png"));
	            imgBertolicioSinPerro = ImageIO.read(getClass().getResource("/imagenes/bertolicio_sin_perro.png"));
	            imgCanicheEnojado = ImageIO.read(getClass().getResource("/imagenes/caniche_enojado.png"));
	            imgFondo = ImageIO.read(getClass().getResource("/imagenes/fondo.png"));
	            imgMenu = ImageIO.read(getClass().getResource("/imagenes/menu.png"));
	        } catch (Exception e) {
	            e.printStackTrace();
	            System.out.println("error cargando imagenes");
	        }
	    }
	
	 private void cargarSonidos() {
	        try {
	            clipInicio = AudioSystem.getClip();
	            clipInicio.open(AudioSystem.getAudioInputStream(getClass().getResource("/sonido/inicio.wav")));

	            clipJuego = AudioSystem.getClip();
	            clipJuego.open(AudioSystem.getAudioInputStream(getClass().getResource("/sonido/juego.wav")));

	            clipGameOver = AudioSystem.getClip();
	            clipGameOver.open(AudioSystem.getAudioInputStream(getClass().getResource("/sonido/game_over.wav")));

	            clipSarten = AudioSystem.getClip();
	            clipSarten.open(AudioSystem.getAudioInputStream(getClass().getResource("/sonido/sarten_sonido.wav")));

	            System.out.println("sonidos cargados correctamente");
	        } catch (Exception e) {
	            e.printStackTrace();
	            System.out.println("error cargando sonidos");
	        }
	    }
	
	private void reproducirSonido(Clip clip, boolean loop) {
		if (clip != null) {
			clip.stop();
			clip.setFramePosition(0);
			if (loop) {
				clip.loop(Clip.LOOP_CONTINUOUSLY);
			} else {
				clip.start();
			}
		}
	}
	
	private void pararSonido(Clip clip) {
		if (clip != null) {
			clip.stop();
		}
	}
	
	private void reproducirSartenSonido() {
		if (clipSarten != null) {
			try {
				clipSarten.stop();
				clipSarten.setFramePosition(0);
				clipSarten.start();
				// programar parada en 0.5 segundos (del segundo 1.0 al 1.5)
				Timer timer = new Timer(500, e -> clipSarten.stop());
				timer.setRepeats(false);
				timer.start();
			} catch (Exception e) {
				System.out.println("Error reproduciendo sonido sarten: " + e.getMessage());
			}
		}
	}
	
	private void iniciarJuego() {
		estadoActual = EstadoJuego.JUGANDO;
		puntos = 0;
		nivel = 1;
		juegoTerminado = false;
		 jugador = new Jugador(ANCHO / 2 - 20, ALTO - 220);
		jugador.vidas = 3;
		generarNivel(nivel);
		
		pararSonido(clipInicio);
		pararSonido(clipGameOver);
		reproducirSonido(clipJuego, true);
	}

	// Genera enemigos según el número de nivel y regula la proporción de tipos.
	private void generarNivel(int n) {
		enemigos.clear();
		balas.clear();
		balasEnemigas.clear();
		kamikazeAtacante = null;

		int filas = 3 + n / 2; // aumenta de a poco
		int cols = 8;

		for (int f = 0; f < filas; f++) {
			for (int c = 0; c < cols; c++) {
				int x = 60 + c * 70;
				int y = 40 + f * 50;
				int tipo = Enemigo.TIPO_NORMAL;

				if (n == 1) {
					tipo = Enemigo.TIPO_NORMAL;
				} else if (n == 2) {
					// pocos shooters
					if (rnd.nextDouble() < 0.18)
						tipo = Enemigo.TIPO_SHOOTER;
				} else if (n == 3) {
					// pocos kamikazes
					if (rnd.nextDouble() < 0.18)
						tipo = Enemigo.TIPO_KAMIKAZE;
				} else {
					// nivel 4+: mezcla con menos normales según sube el nivel
					double r = rnd.nextDouble();
					double probShooter = Math.min(0.3, 0.08 + n * 0.006);
					double probKamikaze = Math.min(0.3, 0.06 + n * 0.006);
					if (r < probShooter)
						tipo = Enemigo.TIPO_SHOOTER;
					else if (r < probShooter + probKamikaze)
						tipo = Enemigo.TIPO_KAMIKAZE;
					else
						tipo = Enemigo.TIPO_NORMAL;
				}

				enemigos.add(new Enemigo(x, y, tipo, n)); // importante: constructor usa nivel
			}
		}

		// programar primer kamikaze (si hay) entre 1s and 4s (se reduce un poco con el nivel)
		long ahora = System.currentTimeMillis();
		int base = Math.max(600, 2000 - n * 50); // reduce tiempo con niveles
		proximoKamikazeTime = ahora + base + rnd.nextInt(2000);
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		// SOLUCIÓN: Permitir que el juego se actualice incluso cuando está pausado
		// para que el menú de pausa se pueda mostrar
		if (estadoActual == EstadoJuego.PAUSADO || estadoActual == EstadoJuego.GAME_OVER) {
			repaint();
			return;
		}
		
		if (estadoActual != EstadoJuego.JUGANDO)
			return;

		// controles
		if (izq)
			jugador.moverIzquierda();
		if (der)
			jugador.moverDerecha();

		// disparo jugador con cooldown 0.5s
		if (espacio) {
			long ahora = System.currentTimeMillis();
			if (ahora - ultimoDisparoJugador >= COOLDOWN_JUGADOR) {
				balas.add(new Bala(jugador.getCentroX() - 2, jugador.y - 10));
				ultimoDisparoJugador = ahora;
				reproducirSartenSonido();
			}
		}

		// mover balas jugador
		for (Iterator<Bala> itB = balas.iterator(); itB.hasNext();) {
			Bala b = itB.next();
			b.mover();
			if (b.y + b.alto < 0)
				itB.remove();
		}

		// mover enemigos
		for (Iterator<Enemigo> itE = enemigos.iterator(); itE.hasNext();) {
			Enemigo en = itE.next();

			// si es el kamikaze que está atacando -> baja en línea recta
			if (en.atacando) {
				// kamikaze baja en línea recta hacia donde estaba el jugador cuando empezó
				en.y += en.velocidad * 3;
				
				// si el kamikaze sale de la pantalla, reaparece arriba y vuelve a la formación
				if (en.y > ALTO + 50) {
					en.y = 40;
					en.atacando = false;
					kamikazeAtacante = null;
				}
			} else {
				en.mover();
			}

			// si el enemigo llega muy abajo y choca con jugador
			if (en.getRect().intersects(jugador.getRect())) {
				jugador.vidas--;
				itE.remove();
				if (en == kamikazeAtacante)
					kamikazeAtacante = null;
				if (jugador.vidas <= 0) {
					juegoTerminado = true;
					estadoActual = EstadoJuego.GAME_OVER;
					pararSonido(clipJuego);
					reproducirSonido(clipGameOver, true);
					return;
				}
				continue;
			}

			// si el enemigo sale del panel por abajo, quitarlo (y liberar atacante)
			if (en.y > ALTO + 50 && !en.atacando) {
				if (en == kamikazeAtacante)
					kamikazeAtacante = null;
				itE.remove();
				continue;
			}

			// shooters: disparan según su temporizador interno
			if (en.tipo == Enemigo.TIPO_SHOOTER) {
				if (en.puedeDisparar()) {
					balasEnemigas.add(new BalaEnemiga(en.getCentroX() - 2, en.y + en.alto + 2));
					en.resetDisparo();
					// cambiar imagen a sin perro cuando dispara
					en.disparando = true;
				}
			}
		}

		// elegir un kamikaze para atacar (solo 1 a la vez)
		long ahora = System.currentTimeMillis();
		if (kamikazeAtacante == null && ahora >= proximoKamikazeTime) {
			// buscar kamikazes vivos que estén alineados con el jugador
			ArrayList<Enemigo> listaK = new ArrayList<>();
			for (Enemigo e2 : enemigos) {
				if (e2.tipo == Enemigo.TIPO_KAMIKAZE && !e2.atacando) {
					// verificar si está aproximadamente alineado con el jugador
					int distancia = Math.abs(e2.getCentroX() - jugador.getCentroX());
					if (distancia < 50) { // rango de alineación
						listaK.add(e2);
					}
				}
			}
			if (!listaK.isEmpty()) {
				Enemigo elegido = listaK.get(rnd.nextInt(listaK.size()));
				elegido.atacando = true;
				elegido.targetX = jugador.getCentroX(); // guardar posición objetivo
				kamikazeAtacante = elegido;
			}
			// programar siguiente intento (reduce con nivel)
			int base = Math.max(500, 2000 - nivel * 80);
			proximoKamikazeTime = ahora + base + rnd.nextInt(2000);
		}

		// mover balas enemigas y colisiones contra jugador
		for (Iterator<BalaEnemiga> it = balasEnemigas.iterator(); it.hasNext();) {
			BalaEnemiga be = it.next();
			be.mover();
			if (be.y > ALTO)
				it.remove();
			else if (be.getRect().intersects(jugador.getRect())) {
				it.remove();
				jugador.vidas--;
				if (jugador.vidas <= 0) {
					juegoTerminado = true;
					estadoActual = EstadoJuego.GAME_OVER;
					pararSonido(clipJuego);
					reproducirSonido(clipGameOver, true);
					return;
				}
			}
		}

		// verificar si las balas de shooters desaparecieron para cambiar imagen
		boolean hayBalasShooters = false;
		for (BalaEnemiga be : balasEnemigas) {
			if (be.esDeShooter) {
				hayBalasShooters = true;
				break;
			}
		}
		
		// si no hay balas de shooters en pantalla, cambiar imagenes de vuelta
		if (!hayBalasShooters) {
			for (Enemigo en : enemigos) {
				if (en.tipo == Enemigo.TIPO_SHOOTER && en.disparando) {
					en.disparando = false;
					// resetear cooldown cuando vuelve la imagen
					en.ultimoDisparo = System.currentTimeMillis();
					en.siguienteDisparo = 1000 + (long) (Math.random() * 3000);
				}
			}
		}

		// colisiones: balas del jugador vs enemigos
		for (Iterator<Bala> itB = balas.iterator(); itB.hasNext();) {
			Bala b = itB.next();
			boolean impacto = false;
			for (Iterator<Enemigo> itE = enemigos.iterator(); itE.hasNext();) {
				Enemigo en = itE.next();
				if (b.getRect().intersects(en.getRect())) {
					en.hp--;
					if (en.hp <= 0) {
						// si era el kamikaze atacante, liberar
						if (en == kamikazeAtacante)
							kamikazeAtacante = null;
						itE.remove();
						puntos += 10;
					}
					impacto = true;
					break;
				}
			}
			if (impacto)
				itB.remove();
		}

		// si ya no quedan enemigos, subir nivel (infinitos)
		if (enemigos.isEmpty()) {
			nivel++;
			generarNivel(nivel);
		}

		repaint();
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		
		switch (estadoActual) {
			case MENU_INICIO:
				dibujarMenuInicio(g);
				break;
			case JUGANDO:
				dibujarJuego(g);
				break;
			case PAUSADO:
				dibujarJuego(g);
				dibujarMenuPausa(g);
				
				break;
			case GAME_OVER:
				dibujarJuego(g);
				dibujarGameOver(g);
				break;
		}
	}
	
	private void dibujarMenuInicio(Graphics g) {
	    // fondo del menu
	    if (imgMenu != null) {
	        g.drawImage(imgMenu, 0, 0, ANCHO, ALTO, null);
	    } else {
	        g.setColor(Color.BLACK);
	        g.fillRect(0, 0, ANCHO, ALTO);
	    }

	    // Controles discretos en la esquina inferior derecha
	    String[] controles = {
	        "⬅️ Izquierda : Mover",
	        "➡️ Derecha   : Mover",
	        "␣ Espacio    : Disparar",
	        "🅿️ P         : Pausa"
	    };

	    Font fontControles = new Font("Monospaced", Font.PLAIN, 14);
	    g.setFont(fontControles);
	    FontMetrics fm = g.getFontMetrics();

	    int separacion = fm.getHeight() + 3;
	    int bloqueAlto = controles.length * separacion + 6;
	    int bloqueAncho = 0;
	    for (String linea : controles) {
	        bloqueAncho = Math.max(bloqueAncho, fm.stringWidth(linea));
	    }

	    // posición desde el borde derecho-inferior
	    int xControles = ANCHO - 10;
	    int yInicio = ALTO - bloqueAlto + fm.getAscent() - 10;

	    // fondo semi-transparente
	    g.setColor(new Color(0, 0, 0, 120));
	    g.fillRect(xControles - bloqueAncho - 10, yInicio - fm.getAscent(), bloqueAncho + 20, bloqueAlto);

	    // dibujar texto alineado a la derecha
	    g.setColor(Color.WHITE);
	    for (int i = 0; i < controles.length; i++) {
	        g.drawString(controles[i], xControles - fm.stringWidth(controles[i]), yInicio + i * separacion);
	    }
	}


	private void dibujarHUD(Graphics g) {
	    // Fuente para todo el HUD
	    g.setFont(new Font("Consolas", Font.BOLD, 24));

	    // --- VIDAS (arriba izquierda) ---
	    int xVidas = 10;
	    int yVidas = 10;
	    int totalVidas = 3;
	    int espacioEntre = 20; // separación entre corazones
	    int tamañoCorazon = 10; // un poquito más grandes

	    for (int i = 0; i < totalVidas; i++) {
	        int x = xVidas + i * espacioEntre;
	        int y = yVidas;

	        if (i < jugador.vidas) {
	            // Corazón lleno rojo
	            g.setColor(Color.RED);
	        } else {
	            // Corazón vacío gris
	            g.setColor(Color.GRAY);
	        }

	        // Dibujar corazón relleno
	        g.fillOval(x, y, tamañoCorazon, tamañoCorazon);
	        g.fillOval(x + tamañoCorazon, y, tamañoCorazon, tamañoCorazon);
	        int[] xs = {x, x + 2 * tamañoCorazon, x + tamañoCorazon};
	        int[] ys = {y + tamañoCorazon / 2, y + tamañoCorazon / 2, y + 2 * tamañoCorazon};
	        g.fillPolygon(xs, ys, 3);
	    }

	    // --- PUNTOS Y NIVEL (arriba derecha) ---
	    String textoPuntos = "Puntos: " + puntos;
	    String textoNivel = "Nivel: " + nivel;

	    FontMetrics fm = g.getFontMetrics();
	    int anchoPuntos = fm.stringWidth(textoPuntos);
	    int anchoNivel = fm.stringWidth(textoNivel);

	    int margenDerecho = 20;
	    int yTexto = yVidas + tamañoCorazon; // misma fila que las vidas

	    // Nivel y puntos a la derecha, separados entre sí
	    g.setColor(Color.YELLOW);
	    g.drawString(textoPuntos, ANCHO - margenDerecho - anchoPuntos - anchoNivel - 20, yTexto);

	    g.setColor(Color.CYAN);
	    g.drawString(textoNivel, ANCHO - margenDerecho - anchoNivel, yTexto);
	}


	
	private void dibujarJuego(Graphics g) {
		// fondo
		if (imgFondo != null) {
			g.drawImage(imgFondo, 0, 0, ANCHO, ALTO, null);
		} else {
			g.setColor(Color.BLACK);
			g.fillRect(0, 0, ANCHO, ALTO);
		}

		dibujarHUD(g);


		// dibujar jugador con imagen - CON ESCALA AUMENTADA
		if (imgChef != null) {
			int anchoEscalado = 80;
			int altoEscalado = 60;
			g.drawImage(imgChef, jugador.x, jugador.y, anchoEscalado, altoEscalado, null);
		} else {
			jugador.dibujar(g);
		}
		
		// dibujar balas con imagen - CON ESCALA AUMENTADA
		for (Bala b : balas) {
			if (imgSarten != null) {
				int anchoEscalado = 20;
				int altoEscalado = 20;
				g.drawImage(imgSarten, b.x, b.y, anchoEscalado, altoEscalado, null);
			} else {
				b.dibujar(g);
			}
		}
		
		// dibujar balas enemigas - CON ESCALA AUMENTADA
		for (BalaEnemiga be : balasEnemigas) {
			if (be.esDeShooter && imgCanicheEnojado != null) {
				int anchoEscalado = 30;
				int altoEscalado = 30;
				g.drawImage(imgCanicheEnojado, be.x, be.y, anchoEscalado, altoEscalado, null);
			} else {
				be.dibujar(g);
			}
		}
		
		// dibujar enemigos con sus respectivas imágenes - CON ESCALA AUMENTADA
		for (Enemigo en : enemigos) {
			BufferedImage img = null;
			
			if (en.tipo == Enemigo.TIPO_NORMAL) {
				img = imgCliente;
			} else if (en.tipo == Enemigo.TIPO_KAMIKAZE) {
				img = imgRata;
			} else if (en.tipo == Enemigo.TIPO_SHOOTER) {
				img = en.disparando ? imgBertolicioSinPerro : imgBertolicioConPerro;
			}
			
			if (img != null) {
				int anchoEscalado = 60;
				int altoEscalado = 60;
				g.drawImage(img, en.x, en.y, anchoEscalado, altoEscalado, null);
			} else {
				en.dibujar(g);
			}
			
			// HP encima (sencillo)
			g.setColor(Color.WHITE);
			g.fillRect(en.x + 4, en.y - 6, Math.max(0, en.hp) * 6, 4);
		}
	}
	
	private void dibujarMenuPausa(Graphics g) {
		// overlay semi-transparente
		g.setColor(new Color(0, 0, 0, 170));
		g.fillRect(0, 0, ANCHO, ALTO);
		
		// título pausa estilo pixel
		g.setColor(Color.BLACK);
		g.setFont(new Font("Monospaced", Font.BOLD, 48));
		g.drawString("PAUSA", ANCHO/2 - 90 + 3, ALTO/2 - 90 + 3);
		g.setColor(Color.WHITE);
		g.drawString("PAUSA", ANCHO/2 - 90, ALTO/2 - 90);
		
		dibujarBoton(g, btnReanudar, "REANUDAR");
		dibujarBoton(g, btnSalir, "SALIR");

	}
	
	private void dibujarBoton(Graphics g, Rectangle rect, String texto) {
	    g.setColor(new Color(100, 100, 100));
	    g.fillRect(rect.x, rect.y, rect.width, rect.height);
	    g.setColor(Color.BLACK);
	    g.drawRect(rect.x, rect.y, rect.width, rect.height);

	    g.setFont(new Font("Monospaced", Font.BOLD, 18));
	    FontMetrics fm = g.getFontMetrics();
	    int xTexto = rect.x + (rect.width - fm.stringWidth(texto)) / 2;
	    int yTexto = rect.y + ((rect.height - fm.getHeight()) / 2) + fm.getAscent();

	    g.setColor(Color.WHITE);
	    g.drawString(texto, xTexto, yTexto);
	}
	
	private void dibujarGameOver(Graphics g) {
		// overlay semi-transparente
		g.setColor(new Color(0, 0, 0, 170));
		g.fillRect(0, 0, ANCHO, ALTO);
		
		// título game over estilo pixel
		String titulo = "GAME OVER";
		Font fontTitulo = new Font("Monospaced", Font.BOLD, 48);
		g.setFont(fontTitulo);
		FontMetrics fm = g.getFontMetrics(fontTitulo);
		int xTitulo = (ANCHO - fm.stringWidth(titulo)) / 2;
		int yTitulo = ALTO / 2 - 100;
		g.setColor(Color.BLACK);
		g.drawString(titulo, xTitulo + 3, yTitulo + 3);
		g.setColor(Color.WHITE);
		g.drawString(titulo, xTitulo, yTitulo);

		
		g.setFont(new Font("Monospaced", Font.BOLD, 18));
		g.drawString("Puntos finales: " + puntos, ANCHO/2 - 70, ALTO/2);
		
		dibujarBoton(g, btnReiniciar, "REINICIAR");
		dibujarBoton(g, btnMenu, "MENU");
	}

	// Controles
	@Override
	public void keyPressed(KeyEvent e) {
		int k = e.getKeyCode();
		
		if (estadoActual == EstadoJuego.JUGANDO) {
			if (k == KeyEvent.VK_LEFT)
				izq = true;
			if (k == KeyEvent.VK_RIGHT)
				der = true;
			if (k == KeyEvent.VK_SPACE)
				espacio = true;
			if (k == KeyEvent.VK_P) {
				estadoActual = EstadoJuego.PAUSADO;
				pararSonido(clipJuego);
				repaint(); // FORZAR REPINTADO INMEDIATO
			}
		} else if (estadoActual == EstadoJuego.PAUSADO) {
			if (k == KeyEvent.VK_P) {
				estadoActual = EstadoJuego.JUGANDO;
				reproducirSonido(clipJuego, true);
				repaint(); // FORZAR REPINTADO INMEDIATO
			}
		} else if (estadoActual == EstadoJuego.MENU_INICIO) {
			if (k == KeyEvent.VK_ENTER) {
				iniciarJuego();
			}
		} else if (estadoActual == EstadoJuego.GAME_OVER) {
			if (k == KeyEvent.VK_ENTER) {
				iniciarJuego();
			}
		}
	}

	@Override
	public void keyReleased(KeyEvent e) {
		int k = e.getKeyCode();
		if (k == KeyEvent.VK_LEFT)
			izq = false;
		if (k == KeyEvent.VK_RIGHT)
			der = false;
		if (k == KeyEvent.VK_SPACE)
			espacio = false;
	}

	@Override
	public void keyTyped(KeyEvent e) {
	}
	
	@Override
	public void mouseClicked(MouseEvent e) {
		Point click = e.getPoint();
		
		if (estadoActual == EstadoJuego.MENU_INICIO) {
			if (btnIniciar.contains(click)) {
				iniciarJuego();
			}
		} else if (estadoActual == EstadoJuego.PAUSADO) {
			if (btnReanudar.contains(click)) {
				estadoActual = EstadoJuego.JUGANDO;
				reproducirSonido(clipJuego, true);
				repaint(); // FORZAR REPINTADO INMEDIATO
			} else if (btnSalir.contains(click)) {
				estadoActual = EstadoJuego.MENU_INICIO;
				pararSonido(clipJuego);
				reproducirSonido(clipInicio, true);
				repaint(); // FORZAR REPINTADO INMEDIATO
			}
		} else if (estadoActual == EstadoJuego.GAME_OVER) {
			if (btnReiniciar.contains(click)) {
				iniciarJuego();
			} else if (btnMenu.contains(click)) {
				estadoActual = EstadoJuego.MENU_INICIO;
				pararSonido(clipGameOver);
				reproducirSonido(clipInicio, true);
				repaint(); // FORZAR REPINTADO INMEDIATO
			}
		}
	}
	
	@Override
	public void mousePressed(MouseEvent e) {}
	@Override
	public void mouseReleased(MouseEvent e) {}
	@Override
	public void mouseEntered(MouseEvent e) {}
	@Override
	public void mouseExited(MouseEvent e) {}
}