import java.sql.Connection;

public class TestConexion {

    public static void main(String[] args) {

        try {

            Connection con =
                    Conexion.conectar();

            System.out.println(
                    "Conexión exitosa"
            );

            con.close();

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}