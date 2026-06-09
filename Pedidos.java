import java.awt.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

public class Pedidos extends JPanel {

    private final Color turquesa         = new Color(0, 190, 185);
    private final Color turquesaClaro    = new Color(235, 247, 247); 
    private final Color turquesaOscuro   = new Color(0, 160, 155);
    private final Color grisBorde        = new Color(215, 225, 225);
    private final Color grisTexto        = new Color(120, 120, 120);

    private final String url      = "jdbc:mysql://localhost:3306/proyecto_perron?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"; 
    private final String usuario  = "root"; 
    private final String password = "Mariana1"; 

    private DefaultTableModel modeloTabla;
    private JTable tabla;

    private JLabel lblContadorTotal, lblContadorComprado, lblContadorPendientes, lblContadorCompletados;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtBuscarPedido;
    private JComboBox<String> cbProveedorPedido;
    private JComboBox<String> cbEstadoPedido;
    private JTextField txtFechaPedido; 

    public Pedidos(ControladorNavegacion navegador) {
        setLayout(new BorderLayout());
        setBackground(turquesaClaro);

        JPanel sidebar = crearSidebar(navegador);
        JPanel principal = new JPanel(new BorderLayout(0, 15));
        principal.setBackground(turquesaClaro);
        principal.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(turquesaClaro);

        JLabel lblTitulo = new JLabel("Pedidos");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 24));
        lblTitulo.setForeground(new Color(40, 60, 60));

        JButton btnNuevo = new JButton("+ Nuevo pedido");
        btnNuevo.setBackground(turquesaOscuro);
        btnNuevo.setForeground(Color.WHITE);
        btnNuevo.setFont(new Font("Arial", Font.BOLD, 13));
        btnNuevo.setPreferredSize(new Dimension(140, 35));
        btnNuevo.setBorderPainted(false);
        btnNuevo.setFocusPainted(false);
        btnNuevo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnNuevo.addActionListener(e -> abrirVentanaNuevoPedido());

        cabecera.add(lblTitulo, BorderLayout.WEST);
        cabecera.add(btnNuevo, BorderLayout.EAST);

        JPanel cuerpo = new JPanel();
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.setBackground(turquesaClaro);

        JPanel panelFiltros = crearSeccionFiltros(); 
        JPanel panelTarjetas = crearSeccionTarjetas();
        JPanel panelTablaContenedor = crearSeccionTabla();

        cuerpo.add(panelFiltros);
        cuerpo.add(Box.createVerticalStrut(15));
        cuerpo.add(panelTarjetas);
        cuerpo.add(Box.createVerticalStrut(15));
        cuerpo.add(panelTablaContenedor);

        principal.add(cabecera, BorderLayout.NORTH);
        principal.add(cuerpo, BorderLayout.CENTER);

        add(sidebar, BorderLayout.WEST);
        add(principal, BorderLayout.CENTER);

        cargarDatosDesdeBD();
    }

    public void cargarDatosDesdeBD() {
        String query = "SELECT p.id_pedido, pr.nombre AS proveedor, p.fecha, p.total_pedido, p.estado, " +
                       "DATE_ADD(p.fecha, INTERVAL 3 DAY) AS fecha_entrega " +
                       "FROM pedido p " +
                       "INNER JOIN proveedor pr ON p.id_proveedor = pr.id_proveedor";

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection con = DriverManager.getConnection(url, usuario, password);
                 Statement stmt = con.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {

                modeloTabla.setRowCount(0);

                while (rs.next()) {
                    int idNum = rs.getInt("id_pedido");
                    String idFormateado = String.format("PED - %06d", idNum); 
                    String proveedor = rs.getString("proveedor");
                    String fecha = rs.getString("fecha");
                    double totalNum = rs.getDouble("total_pedido"); 
                    String estado = rs.getString("estado");
                    String fechaEntrega = rs.getString("fecha_entrega");

                    if (estado != null && !estado.isEmpty()) {
                        estado = estado.substring(0, 1).toUpperCase() + estado.substring(1).toLowerCase();
                    }

                    modeloTabla.addRow(new Object[]{
                        idFormateado, proveedor, fecha, String.format("$%,.2f", totalNum), estado, fechaEntrega, "" 
                    });
                }
                actualizarTarjetasEstadisticas();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar pedidos de MySQL:\n" + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void actualizarTarjetasEstadisticas() {
        int totalPedidos = modeloTabla.getRowCount();
        double totalComprado = 0;
        int pendientes = 0;
        int completados = 0;

        for (int i = 0; i < totalPedidos; i++) {
            try {
                String totalStr = modeloTabla.getValueAt(i, 3).toString().replace("$", "").replace(",", "");
                totalComprado += Double.parseDouble(totalStr);
            } catch (Exception e) {}

            String estado = modeloTabla.getValueAt(i, 4).toString();
            if ("Pendiente".equalsIgnoreCase(estado)) pendientes++;
            if ("Completado".equalsIgnoreCase(estado) || "Recibido".equalsIgnoreCase(estado)) completados++;
        }

        lblContadorTotal.setText(String.valueOf(totalPedidos));
        lblContadorComprado.setText(String.format("$%,.2f", totalComprado));
        lblContadorPendientes.setText(String.valueOf(pendientes));
        lblContadorCompletados.setText(String.valueOf(completados));
    }

    private void eliminarPedidoDeBD(String idFormateado, int filaModelo) {
        int idReal = 0;
        try {
            idReal = Integer.parseInt(idFormateado.replace("PED - ", "").trim());
        } catch (Exception e) { return; }

        String sql = "DELETE FROM pedido WHERE id_pedido = ?";
        try (Connection con = DriverManager.getConnection(url, usuario, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReal);
            if (ps.executeUpdate() > 0) {
                modeloTabla.removeRow(filaModelo); 
                actualizarTarjetasEstadisticas();
                JOptionPane.showMessageDialog(this, "Pedido eliminado correctamente.", "Éxito", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "No se puede eliminar por integridad de datos:\n" + e.getMessage(), "Error SQL", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void abrirVentanaNuevoPedido() {
        Window parentWindow = SwingUtilities.windowForComponent(this);
        JDialog dialogo = new JDialog(parentWindow, "Registrar Nuevo Pedido", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setSize(380, 320);
        dialogo.setLocationRelativeTo(parentWindow);
        dialogo.setLayout(new BorderLayout());

        JPanel pnlForm = new JPanel(new GridLayout(4, 1, 10, 10));
        pnlForm.setBorder(new EmptyBorder(20, 20, 20, 20));
        pnlForm.setBackground(Color.WHITE);

        JPanel f1 = new JPanel(new BorderLayout(5, 5)); f1.setBackground(Color.WHITE);
        JLabel lProv = new JLabel("Selecciona Proveedor:"); lProv.setFont(new Font("Arial", Font.BOLD, 12));
        JComboBox<String> cbProvForm = new JComboBox<>();
        for (int i = 1; i < cbProveedorPedido.getItemCount(); i++) cbProvForm.addItem(cbProveedorPedido.getItemAt(i));
        f1.add(lProv, BorderLayout.NORTH); f1.add(cbProvForm, BorderLayout.CENTER);

        JPanel f2 = new JPanel(new BorderLayout(5, 5)); f2.setBackground(Color.WHITE);
        JLabel lTotal = new JLabel("Monto Total ($):"); lTotal.setFont(new Font("Arial", Font.BOLD, 12));
        JTextField txtTotalForm = new JTextField();
        f2.add(lTotal, BorderLayout.NORTH); f2.add(txtTotalForm, BorderLayout.CENTER);

        JPanel f3 = new JPanel(new BorderLayout(5, 5)); f3.setBackground(Color.WHITE);
        JLabel lFecha = new JLabel("Fecha (AAAA-MM-DD):"); lFecha.setFont(new Font("Arial", Font.BOLD, 12));
        JTextField txtFechaForm = new JTextField(new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()));
        f3.add(lFecha, BorderLayout.NORTH); f3.add(txtFechaForm, BorderLayout.CENTER);

        pnlForm.add(f1); pnlForm.add(f2); pnlForm.add(f3);

        JPanel pnlBotones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        pnlBotones.setBackground(new Color(245, 250, 250));
        JButton btnCancelar = new JButton("Cancelar"); btnCancelar.addActionListener(e -> dialogo.dispose());
        JButton btnGuardar = new JButton("Guardar Pedido"); btnGuardar.setBackground(turquesaOscuro); btnGuardar.setForeground(Color.WHITE);
        
        btnGuardar.addActionListener(e -> {
            String provSel = cbProvForm.getSelectedItem().toString();
            String monto = txtTotalForm.getText().trim();
            String fecha = txtFechaForm.getText().trim();

            if(monto.isEmpty() || fecha.isEmpty()) return;

            try (Connection con = DriverManager.getConnection(url, usuario, password)) {
                int idProv = 0;
                PreparedStatement ps1 = con.prepareStatement("SELECT id_proveedor FROM proveedor WHERE nombre = ?");
                ps1.setString(1, provSel);
                ResultSet rs = ps1.executeQuery();
                if(rs.next()) idProv = rs.getInt("id_proveedor");

                PreparedStatement ps2 = con.prepareStatement("INSERT INTO pedido (id_proveedor, fecha, total_pedido, estado) VALUES (?, ?, ?, 'Pendiente')");
                ps2.setInt(1, idProv); ps2.setString(2, fecha); ps2.setDouble(3, Double.parseDouble(monto));
                ps2.executeUpdate();

                dialogo.dispose();
                cargarDatosDesdeBD();
            } catch(Exception ex) { JOptionPane.showMessageDialog(dialogo, "Error: " + ex.getMessage()); }
        });

        pnlBotones.add(btnCancelar); pnlBotones.add(btnGuardar);
        dialogo.add(pnlForm, BorderLayout.CENTER); dialogo.add(pnlBotones, BorderLayout.SOUTH);
        dialogo.setVisible(true);
    }

    private JPanel crearSeccionFiltros() {
        JPanel panelFiltros = new JPanel(new BorderLayout(15, 0));
        panelFiltros.setBackground(turquesaClaro);
        panelFiltros.setMaximumSize(new Dimension(Short.MAX_VALUE, 65));

        JPanel inputs = new JPanel(new GridLayout(1, 4, 15, 0));
        inputs.setBackground(turquesaClaro);

        JPanel p1 = new JPanel(new BorderLayout(0, 5)); p1.setBackground(turquesaClaro);
        JLabel l1 = new JLabel("Buscar pedido"); l1.setFont(new Font("Arial", Font.BOLD, 11)); txtBuscarPedido = new JTextField();
        txtBuscarPedido.setBorder(BorderFactory.createLineBorder(grisBorde, 1)); p1.add(l1, BorderLayout.NORTH); p1.add(txtBuscarPedido, BorderLayout.CENTER);

        JPanel p2 = new JPanel(new BorderLayout(0, 5)); p2.setBackground(turquesaClaro);
        JLabel l2 = new JLabel("Proveedor"); l2.setFont(new Font("Arial", Font.BOLD, 11));
        cbProveedorPedido = new JComboBox<>(new String[]{"Todos los proveedores", "Nestlé Purina México", "Royal Canin México", "Mars Petcare México", "Boehringer Ingelheim Vet", "MSD Salud Animal México", "Kong Company Distribuidora"});
        cbProveedorPedido.setBackground(Color.WHITE); p2.add(l2, BorderLayout.NORTH); p2.add(cbProveedorPedido, BorderLayout.CENTER);

        JPanel p3 = new JPanel(new BorderLayout(0, 5)); p3.setBackground(turquesaClaro);
        JLabel l3 = new JLabel("Estado"); l3.setFont(new Font("Arial", Font.BOLD, 11));
        cbEstadoPedido = new JComboBox<>(new String[]{"Todos los estados", "Pendiente", "Completado", "Cancelado"});
        cbEstadoPedido.setBackground(Color.WHITE); p3.add(l3, BorderLayout.NORTH); p3.add(cbEstadoPedido, BorderLayout.CENTER);

        JPanel p4 = new JPanel(new BorderLayout(0, 5)); p4.setBackground(turquesaClaro);
        JLabel l4 = new JLabel("Filtrar por fecha"); l4.setFont(new Font("Arial", Font.BOLD, 11)); txtFechaPedido = new JTextField(); 
        txtFechaPedido.setBorder(BorderFactory.createLineBorder(grisBorde, 1)); p4.add(l4, BorderLayout.NORTH); p4.add(txtFechaPedido, BorderLayout.CENTER);

        inputs.add(p1); inputs.add(p2); inputs.add(p3); inputs.add(p4);
        panelFiltros.add(inputs, BorderLayout.CENTER);

        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { aplicarFiltroscombinados(); }
            @Override public void removeUpdate(DocumentEvent e) { aplicarFiltroscombinados(); }
            @Override public void changedUpdate(DocumentEvent e) { aplicarFiltroscombinados(); }
        };
        txtBuscarPedido.getDocument().addDocumentListener(dl); txtFechaPedido.getDocument().addDocumentListener(dl); 
        cbProveedorPedido.addActionListener(e -> aplicarFiltroscombinados()); cbEstadoPedido.addActionListener(e -> aplicarFiltroscombinados());

        return panelFiltros;
    }

    private void aplicarFiltroscombinados() {
        if (sorter == null) return;
        java.util.List<RowFilter<Object, Object>> filtros = new java.util.ArrayList<>();
        String texto = txtBuscarPedido.getText().trim();
        if (!texto.isEmpty()) filtros.add(RowFilter.regexFilter("(?i)" + texto, 0, 1));
        String prov = cbProveedorPedido.getSelectedItem().toString();
        if (!prov.equals("Todos los proveedores")) filtros.add(RowFilter.regexFilter("^" + prov + "$", 1));
        String est = cbEstadoPedido.getSelectedItem().toString();
        if (!est.equals("Todos los estados")) filtros.add(RowFilter.regexFilter("^" + est + "$", 4));
        String f = txtFechaPedido.getText().trim();
        if (!f.isEmpty()) filtros.add(RowFilter.regexFilter("(?i)" + f, 2));
        
        if (filtros.isEmpty()) sorter.setRowFilter(null);
        else sorter.setRowFilter(RowFilter.andFilter(filtros));
    }

    private JPanel crearSeccionTarjetas() {
        JPanel panelTarjetas = new JPanel(new GridLayout(1, 4, 15, 0));
        panelTarjetas.setBackground(turquesaClaro);
        panelTarjetas.setMaximumSize(new Dimension(Short.MAX_VALUE, 75));
        lblContadorTotal = new JLabel("-"); lblContadorComprado = new JLabel("-");
        lblContadorPendientes = new JLabel("-"); lblContadorCompletados = new JLabel("-");
        panelTarjetas.add(crearTarjetaEstadistica("Total pedidos", lblContadorTotal, "Este mes", new Color(215, 230, 250)));
        panelTarjetas.add(crearTarjetaEstadistica("Total comprado", lblContadorComprado, "Este mes", new Color(215, 245, 230)));
        panelTarjetas.add(crearPedidoTarjeta("Pendientes", lblContadorPendientes, "por recibir", new Color(255, 245, 210)));
        panelTarjetas.add(crearTarjetaEstadistica("Completado", lblContadorCompletados, "Este mes", new Color(240, 230, 250)));
        return panelTarjetas;
    }

    private JPanel crearTarjetaEstadistica(String t, JLabel v, String s, Color c) {
        JPanel tarjeta = new JPanel(new BorderLayout(12, 0)); tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(grisBorde,1), BorderFactory.createEmptyBorder(10,12,10,12)));
        JPanel cc = new JPanel(); cc.setBackground(c); cc.setPreferredSize(new Dimension(35,35));
        JPanel txt = new JPanel(new GridLayout(3,1,0,2)); txt.setBackground(Color.WHITE);
        JLabel lt = new JLabel(t); lt.setFont(new Font("Arial", Font.PLAIN, 11)); lt.setForeground(grisTexto); v.setFont(new Font("Arial", Font.BOLD, 14));
        JLabel ls = new JLabel(s); ls.setFont(new Font("Arial", Font.PLAIN, 10)); ls.setForeground(grisTexto);
        txt.add(lt); txt.add(v); txt.add(ls); tarjeta.add(cc, BorderLayout.WEST); tarjeta.add(txt, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPedidoTarjeta(String t, JLabel v, String s, Color c) { return crearTarjetaEstadistica(t, v, s, c); }

    private JPanel crearSeccionTabla() {
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setBackground(Color.WHITE);
        contenedor.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(grisBorde,1), BorderFactory.createEmptyBorder(15,15,10,15)));

        String[] columnas = { "N° Pedido", "Proveedor", "Fecha", "Total", "Estado", "Fecha Entrega", "Acciones" };
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 6; } // Permitimos edición solo en columna de botones
        };

        tabla = new JTable(modeloTabla);
        sorter = new TableRowSorter<>(modeloTabla);
        tabla.setRowSorter(sorter);
        tabla.setRowHeight(32);
        tabla.setShowVerticalLines(false);

        // Diseñar Celda de Acciones de Forma Segura usando un panel contenedor interactivo
        tabla.getColumnModel().getColumn(6).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(6).setCellRenderer(new PanelAccionesRenderer());
        tabla.getColumnModel().getColumn(6).setCellEditor(new PanelAccionesEditor());

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        contenedor.add(scroll, BorderLayout.CENTER);
        return contenedor;
    }

private class PanelAccionesRenderer extends JPanel implements TableCellRenderer {
        public PanelAccionesRenderer() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4)); 
            setOpaque(true);
            String[] icons = {"Iconos/view.png", "Iconos/edit.png", "Iconos/trash.png"};
            for (String r : icons) {
                add(new JLabel(new ImageIcon(new ImageIcon(r).getImage().getScaledInstance(14, 14, Image.SCALE_SMOOTH))));
            }
        }

        @Override 
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setBackground(s ? t.getSelectionBackground() : Color.WHITE); 
            return this;
        }
    }

    private class PanelAccionesEditor extends AbstractCellEditor implements TableCellEditor {
        private JPanel panel;
        public PanelAccionesEditor() {
            panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); panel.setBackground(Color.WHITE);
            JButton bView = new JButton(new ImageIcon(new ImageIcon("Iconos/view.png").getImage().getScaledInstance(14,14,Image.SCALE_SMOOTH)));
            JButton bEdit = new JButton(new ImageIcon(new ImageIcon("Iconos/edit.png").getImage().getScaledInstance(14,14,Image.SCALE_SMOOTH)));
            JButton bDel = new JButton(new ImageIcon(new ImageIcon("Iconos/trash.png").getImage().getScaledInstance(14,14,Image.SCALE_SMOOTH)));
            
            Dimension dim = new Dimension(22,22); bView.setPreferredSize(dim); bEdit.setPreferredSize(dim); bDel.setPreferredSize(dim);

            bView.addActionListener(e -> { fireEditingStopped(); JOptionPane.showMessageDialog(null, "Detalles del pedido."); });
            bEdit.addActionListener(e -> { fireEditingStopped(); JOptionPane.showMessageDialog(null, "Editar estado del pedido."); });
            
            bDel.addActionListener(e -> {
                fireEditingStopped();
                int filaVisual = tabla.getSelectedRow();
                if(filaVisual != -1) {
                    int filaModelo = tabla.convertRowIndexToModel(filaVisual);
                    String id = modeloTabla.getValueAt(filaModelo, 0).toString();
                    if(JOptionPane.showConfirmDialog(null, "¿Eliminar permanentemente " + id + "?", "Alerta", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                        eliminarPedidoDeBD(id, filaModelo);
                    }
                }
            });
            panel.add(bView); panel.add(bEdit); panel.add(bDel);
        }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) { return panel; }
        @Override public Object getCellEditorValue() { return ""; }
    }

private JPanel crearSidebar(ControladorNavegacion navegador) {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(turquesa);
        sidebar.setPreferredSize(new Dimension(200, 600));

        // Lista de opciones del menú
        String[][] items = {
            {"Iconos/home.png",             "INICIO"},
            {"Iconos/shopping-cart.png",    "VENTAS"},
            {"Iconos/cube.png",             "PRODUCTOS"},
            {"Iconos/users-alt.png",        "PROVEEDORES"},
            {"Iconos/truck-side.png",       "PEDIDOS"},
            {"Iconos/book-alt.png",         "REPORTES"},
            {"Iconos/users.png",            "USUARIOS"},
            {"Iconos/search-alt.png",       "TICKETS"},
            {"Iconos/sign-out-alt (1).png", "REGRESAR"}
        };

        for (String[] item : items) {
            String ruta = item[0];
            String texto = item[1];
            
            JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
            fila.setMaximumSize(new Dimension(200, 55));
            fila.setCursor(new Cursor(Cursor.HAND_CURSOR));
            fila.setBackground(turquesa);

            JLabel icono = new JLabel();
            ImageIcon img = new ImageIcon(ruta);
            if (img.getImage() != null) {
                icono.setIcon(new ImageIcon(img.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH)));
            }

            JLabel lbl = new JLabel(texto);
            lbl.setForeground(Color.WHITE);
            lbl.setFont(new Font("Arial", Font.BOLD, 13));

            fila.add(icono);
            fila.add(lbl);

            // Efecto hover y navegación
            fila.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent e) { fila.setBackground(turquesaOscuro); }
                public void mouseExited(java.awt.event.MouseEvent e) { fila.setBackground(turquesa); }
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (navegador != null) {
                        switch (texto) {
                            case "INICIO"    -> navegador.mostrarPestana("INICIO");
                            case "VENTAS"    -> navegador.mostrarPestana("VENTAS");
                            case "PRODUCTOS" -> navegador.mostrarPestana("PRODUCTOS");
                            case "PEDIDOS"   -> navegador.mostrarPestana("PEDIDOS");
                            case "TICKETS"   -> navegador.mostrarPestana("TICKETS");
                            case "REGRESAR"  -> navegador.cerrarSesion();
                        }
                    }
                }
            });
            sidebar.add(fila);
        }
        return sidebar;
    }
}