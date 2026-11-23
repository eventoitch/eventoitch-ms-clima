package mx.edu.itch.eventoitch.clima.service;

/**
 * Traduce los códigos WMO del proveedor a una descripción en español. Los códigos WMO crecen con la
 * severidad, así que el código más alto de un horario representa su peor condición.
 */
public final class CondicionClimatica {

    private static final int TORMENTA_ELECTRICA = 95;

    private CondicionClimatica() {
    }

    public static String describir(int codigo) {
        if (codigo == 0) return "Despejado";
        if (codigo == 1) return "Mayormente despejado";
        if (codigo == 2) return "Parcialmente nublado";
        if (codigo == 3) return "Nublado";
        if (codigo == 45 || codigo == 48) return "Niebla";
        if (codigo >= 51 && codigo <= 57) return "Llovizna";
        if (codigo >= 61 && codigo <= 67) return "Lluvia";
        if (codigo >= 71 && codigo <= 77) return "Nieve";
        if (codigo >= 80 && codigo <= 82) return "Chubascos";
        if (codigo == 85 || codigo == 86) return "Chubascos de nieve";
        if (codigo == TORMENTA_ELECTRICA) return "Tormenta eléctrica";
        if (codigo == 96 || codigo == 99) return "Tormenta eléctrica con granizo";
        return "Desconocida";
    }

    public static boolean esTormenta(int codigo) {
        return codigo >= TORMENTA_ELECTRICA;
    }

    /**
     * Versión para consultas ya guardadas, que conservan la descripción y no el código.
     */
    public static boolean esTormenta(String descripcion) {
        return descripcion.startsWith(describir(TORMENTA_ELECTRICA));
    }
}
