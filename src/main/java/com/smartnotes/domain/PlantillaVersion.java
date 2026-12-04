package com.smartnotes.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "plantilla_version")
public class PlantillaVersion implements Serializable {
    
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_version")
    private Integer idVersion;

    @ManyToOne
    @JoinColumn(name = "id_plantilla", nullable = false)
    private Plantilla plantilla;

    @Column(name = "numero_version", nullable = false)
    private Integer numeroVersion;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 300)
    private String descripcion;

    @Column(name = "tipo_asociado", length = 100)
    private String tipoAsociado;

    @Column(length = 100)
    private String categoria;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenido;

    @Column(name = "requiere_evidencia", nullable = false)
    private boolean requiereEvidencia;

    @Column(nullable = false)
    private boolean activo;

    @Column(length = 500)
    private String roles;

    @Column(columnDefinition = "TEXT")
    private String variables;

    @ManyToOne
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @Column(name = "fecha_version", insertable = false, updatable = false)
    private LocalDateTime fechaVersion;
    
}
