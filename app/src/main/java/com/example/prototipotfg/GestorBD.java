package com.example.prototipotfg;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

// Clase para la gestión de la base de datos SQLite, creando tablas y manejando operaciones CRUD (Crear, Leer, Actualizar, Borrar)
public class GestorBD extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "blackstories.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TAG = "GestorBD";

    /**
     * Constructor: Inicializa el gestor de la base de datos.
     * @param context Contexto de la aplicación.
     */
    public GestorBD(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Crea las tablas de la base de datos (Usuarios, Cartas, Partidas, Preguntas) la primera vez que se accede.
     * @param db La instancia de la base de datos.
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        // Tabla Usuarios
        db.execSQL("CREATE TABLE Usuarios (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nombre TEXT NOT NULL," +
                "rol TEXT NOT NULL" +
                ");");
        Log.d(TAG, "Tabla Usuarios creada.");

        // Tabla Cartas
        db.execSQL("CREATE TABLE Cartas (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "titulo TEXT NOT NULL," +
                "pista TEXT NOT NULL," +
                "historia TEXT NOT NULL" +
                ");");
        Log.d(TAG, "Tabla Cartas creada.");

        // Tabla Partidas
        db.execSQL("CREATE TABLE Partidas (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "anfitrion_id INTEGER NOT NULL," +
                "carta_id INTEGER NOT NULL," +
                "FOREIGN KEY(anfitrion_id) REFERENCES Usuarios(id)," +
                "FOREIGN KEY(carta_id) REFERENCES Cartas(id)" +
                ");");
        Log.d(TAG, "Tabla Partidas creada.");

        // Tabla Preguntas
        db.execSQL("CREATE TABLE Preguntas (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "partida_id INTEGER NOT NULL," +
                "jugador_id INTEGER NOT NULL," +
                "contenido TEXT NOT NULL," +
                "respuesta TEXT NOT NULL," +
                "respuesta_anfitrion TEXT," +
                "fecha_pregunta DATETIME DEFAULT CURRENT_TIMESTAMP," +
                "fecha_respuesta DATETIME," +
                "FOREIGN KEY(partida_id) REFERENCES Partidas(id)," +
                "FOREIGN KEY(jugador_id) REFERENCES Usuarios(id)" +
                ");");
        Log.d(TAG, "Tabla Preguntas creada.");

        insertarCartasIniciales(db);
    }

    /**
     * Actualiza la base de datos si la versión cambia, eliminando todas las tablas y recreándolas.
     * @param db La instancia de la base de datos.
     * @param oldVersion Versión antigua de la base de datos.
     * @param newVersion Nueva versión de la base de datos.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(TAG, "Actualizando la base de datos de la versión " + oldVersion + " a " + newVersion + ", lo que destruirá todos los datos antiguos.");
        db.execSQL("DROP TABLE IF EXISTS Preguntas");
        db.execSQL("DROP TABLE IF EXISTS Partidas");
        db.execSQL("DROP TABLE IF EXISTS Cartas");
        db.execSQL("DROP TABLE IF EXISTS Usuarios");
        onCreate(db);
    }

    /**
     * Inserta cartas predefinidas en la tabla de Cartas.
     * @param db La instancia de la base de datos.
     */
    private void insertarCartasIniciales(SQLiteDatabase db) {
        insertarCarta(db, "Lleno hasta reventar",
                "Una cena más ligera le hubiera salvado la vida.",
                "Después de que el glotón lobo malvado hubo devorado, primero a la abuela " +
                        "de Caperucita Roja y, más tarde, con la ayuda de un disfraz, a la " +
                        "infortunada joven encapuchada, apareció en escena un cazador. Éste sacó a " +
                        "las dos mujeres, aún vivas, del estómago del lobo, lo rellenó con piedras " +
                        "y dejó a la fiera con serios problemas estomacales.");

        insertarCarta(db, "Amor en las alturas",
                "A causa de un amor no correspondido, Bill echó a volar. No volvería a hacerlo nunca más.",
                "King Kong, un gorila gigante, fue presentado en Nueva York como una " +
                        "atracción de feria. El enorme simio, dotado de una fuerza extraordinaria, " +
                        "había conseguido liberarse y se apresuró a buscar, por toda la ciudad, " +
                        "a la belleza rubia de la que se había enamorado, hasta dar con ella.\n" +
                        "\n" +
                        "Kong escaló, con la aterrorizada joven en una de sus manos, el " +
                        "Empire State Building. Varios pilotos recibieron la orden de sobrevolar " +
                        "con sus aviones la cima del rascacielos y ametrallar al monstruo. Uno " +
                        "de ellos -Bill- se acercó demasiado. King Kong destrozó una de sus alas y " +
                        "el aparato de Bill se hizo pedazos en las calles de Nueva York.");

        insertarCarta(db, "Valores internos",
                "Un estómago lleno les trajo la muerte.",
                "Para acabar con el largo y dramático asedio de Troya, los griegos " +
                        "construyeron un gigantesco caballo de madera simulando una ofrenda de " +
                        "despedida a los dioses. En su estómago se escondieron los soldados, " +
                        "mientras el resto del ejército simuló navegar de vuelta a casa.\n" +
                        "\n" +
                        "Un heraldo anunció a los troyanos que se trataba de un regalo de los " +
                        "griegos a la diosa Atenea, y que protegería a la ciudad si los troyanos " +
                        "lo introducían en sus murallas, cosa que hicieron. Durante la noche, " +
                        "los soldados salieron de su escondite y abrieron las puertas de la ciudad " +
                        "al ejército griego, que había regresado sin que nadie se diera cuenta. " +
                        "Troya fue destruida mientras todos dormían.");

        insertarCarta(db, "Los ojos del observador",
                "Tras su muerte, su retrato era la viva imagen de la salud.",
                "El vividor Dorian Gray ofreció su alma a cambio de permanecer por siempre joven y hermoso." +
                        "\n" +
                        "Así, pudo llevar una vida de vicio sin que sus consecuencias se " +
                        "reflejaran en su rostro -en su lugar, era su retrato el que envejecía y " +
                        "sufría con su desenfreno." +
                        "\n" +
                        "Años más tarde Dorian, cansado de su vida disoluta y vacía, intentó, " +
                        "en vano, volver a una vida respetable. Finalmente rompió el cuadro, " +
                        "cuyo rostro aparecía horriblemente desfigurado, con la esperanza de " +
                        "salvar su alma y de limpiar su conciencia de tantos crímenes." +
                        "\n" +
                        "Un poco más tarde, encontraron su cadáver, transformado hasta ser casi irreconocible." +
                        "Ahora el retrato mostraba a Gray en la flor de la juventud.");

        insertarCarta(db, "Bocado fatal",
                "Su felicidad comenzó con un mordisco, pero no duró mucho más.",
                "Tras semanas de privación, Gollum había conseguido quitar a Frodo el " +
                        "Anillo del Poder, en la cumbre de la Montaña del Destino - mordiéndole " +
                        "el dedo en el que portaba la joya. Exultante de alegría, empezó a bailar " +
                        "pero tropezó y cayó al volcán. Disfrutó sólo un momento de su recuperado " +
                        "tesoro, antes de arder con él en el fuego de la Montaña del Destino.");

        insertarCarta(db, "Protectora de animales",
                "Una jubilada caritativa precipitó a una pequeña ciudad en el caos.",
                "La abuela Bertie cuidaba de su nieto, cuyos padres estaban en viaje de " +
                        "negocios. Cuando el pequeño se fue a la cama, la anciana se quedó " +
                        "dormida frente al televisor. Cuando despertó, alrededor de la una de " +
                        "la madrugada, vio a una adorable y peluda criatura -el regalo de Navidad " +
                        "para su nieto-, que contemplaba con anhelo la bolsa de palomitas con " +
                        "la que se había quedado dormida en el sillón." +
                        "\n" +
                        "La vieja dama se compadeció de la criatura y le dio de comer, con " +
                        "fatales consecuencias: el animal era un Mogwai, una gentil criaturilla " +
                        "que si se alimenta después de la medianoche, se transforma en un " +
                        "malvado Gremlin." +
                        "\n" +
                        "La aterrorizada anciana trató de asustar a la criatura, e intentó " +
                        "ahuyentarla con la manguera del jardín, pero el agua hizo que el pequeño " +
                        "monstruo se multiplicara cien veces. La horda salvaje se desperdigó por " +
                        "el vecindario, causando estragos en la ciudad.");

        insertarCarta(db, "A falta de pan",
                "El tamaño de un niño hizo sudar a una mujer.",
                "Después que la malvada bruja hubo capturado a Hansel y Gretel y tras " +
                        "engordar al pequeño Hansel debidamente, encendió el horno de su cabaña " +
                        "para preparar una deliciosa receta. La bruja ordenó entonces a Gretel " +
                        "comprobar si el horno ya estaba lo suficientemente caliente. Gretel " +
                        "respondió que era muy pequeña para llegar al horno y controlar " +
                        "adecuadamente la temperatura." +
                        "\n" +
                        "La bruja se inclinó sobre el horno, metiendo la cabeza para comprobarlo, " +
                        "y entonces Gretel la empujó al interior. La vieja bruja cayó de cabeza " +
                        "en el horno y Gretel cerró la puerta tras ella. Poco después, Hansel " +
                        "había sido liberado y en la casa de la bruja olía deliciosamente a asado...");

        insertarCarta(db, "El elefante en la tienda de porcelana",
                "A pesar de que todos lo conocían, los clientes gritaron cuando el visitante entró en la tienda.",
                "El visitante entró en la tienda, no a través de la puerta, sino " +
                        "de la pared. Se trataba de Godzilla, un enorme dinosaurio que había " +
                        "mutado a causa de la radiación. El gigantesco monstruo, de unos cien " +
                        "metros de altura, acababa de emerger de las profundidades del mar para " +
                        "arrasar Tokio según su costumbre habitual. La pequeña tienda era un " +
                        "simple estorbo para su poderosa cola. Segundos más tarde, donde antes " +
                        "se encontraba el edificio, no quedaba  más que una pila de polvorientos escombros.");
    }

    /**
     * Inserta una sola carta en la base de datos.
     * @param db La instancia de la base de datos.
     * @param titulo Título de la carta.
     * @param pista Pista de la carta.
     * @param historia Historia completa de la carta.
     * @return El ID de la nueva fila insertada, o -1 si hubo un error.
     */
    private long insertarCarta(SQLiteDatabase db, String titulo, String pista, String historia) {
        ContentValues values = new ContentValues();
        values.put("titulo", titulo);
        values.put("pista", pista);
        values.put("historia", historia);
        long id = db.insert("Cartas", null, values);
        if (id == -1) {
            Log.e(TAG, "Error al insertar la carta: " + titulo);
        } else {
            Log.d(TAG, "Carta insertada: " + titulo + " con ID: " + id);
        }
        return id;
    }

    /**
     * Inserta un nuevo usuario en la base de datos.
     * @param nombre Nombre del usuario.
     * @param rol Rol del usuario (ej. "anfitrion", "jugador").
     * @return El ID de la nueva fila insertada, o -1 si hubo un error.
     */
    public long insertarUsuario(String nombre, String rol) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("nombre", nombre);
        values.put("rol", rol);
        long id = -1;
        try {
            id = db.insert("Usuarios", null, values);
            if (id != -1) {
                Log.d(TAG, "Usuario insertado: " + nombre + " con ID: " + id);
            } else {
                Log.e(TAG, "Error al insertar usuario: " + nombre);
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción al insertar usuario", e);
        }
        return id;
    }


    /** Crea una nueva partida en la base de datos.
     * @param anfitrionId ID del usuario anfitrión.
     * @param cartaId ID de la carta seleccionada para la partida.
     * @return El ID de la nueva fila insertada, o -1 si hubo un error.
     */
    public long crearPartida(int anfitrionId, int cartaId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("anfitrion_id", anfitrionId);
        values.put("carta_id", cartaId);
        long id = -1;
        try {
            id = db.insert("Partidas", null, values);
            if (id != -1) {
                Log.d(TAG, "Partida creada con ID: " + id + ", Anfitrión: " + anfitrionId + ", Carta: " + cartaId);
            } else {
                Log.e(TAG, "Error al crear partida.");
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción al crear partida", e);
        }
        return id;
    }

    /**
     * Obtiene todas las cartas de la base de datos.
     * @return Un Cursor con todas las filas de la tabla Cartas.
     */
    public Cursor obtenerTodasLasCartas() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query("Cartas", new String[]{"id", "titulo", "pista", "historia"},
                null, null, null, null, null);
    }

    /**
     * Obtiene un número específico de cartas aleatorias de la base de datos.
     * @param limite El número máximo de cartas a obtener.
     * @return Un Cursor con las cartas aleatorias.
     */
    public Cursor obtenerCartasAleatorias(int limite) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT id, titulo, pista, historia FROM Cartas ORDER BY RANDOM() LIMIT ?",
                new String[]{String.valueOf(limite)});
    }

    /**
     * Obtiene la historia completa de una carta específica por su ID.
     * @param cartaId El ID de la carta.
     * @return La historia de la carta, o null si no se encuentra o hay un error.
     */
    public String obtenerHistoriaCarta(int cartaId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        String historia = null;
        try {
            cursor = db.query("Cartas", new String[]{"historia"}, "id = ?",
                    new String[]{String.valueOf(cartaId)}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int historiaIndex = cursor.getColumnIndexOrThrow("historia");
                historia = cursor.getString(historiaIndex);
                Log.d(TAG, "Historia obtenida para carta ID " + cartaId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al obtener historia de carta ID " + cartaId, e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return historia;
    }

    /**
     * Obtiene el título y la pista de una carta específica por su ID.
     * @param cartaId El ID de la carta.
     * @return Un array de String con el título y la pista, o null si no se encuentra o hay un error.
     */
    public String[] obtenerTituloYPistaCarta(int cartaId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        String[] datosCarta = null;
        try {
            cursor = db.query("Cartas", new String[]{"titulo", "pista"}, "id = ?",
                    new String[]{String.valueOf(cartaId)}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int tituloIndex = cursor.getColumnIndexOrThrow("titulo");
                int pistaIndex = cursor.getColumnIndexOrThrow("pista");
                datosCarta = new String[]{cursor.getString(tituloIndex), cursor.getString(pistaIndex)};
                Log.d(TAG, "Título y pista obtenidos para carta ID " + cartaId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al obtener título y pista de carta ID " + cartaId, e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return datosCarta;
    }
}