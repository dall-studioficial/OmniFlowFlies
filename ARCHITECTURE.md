# OmniFlow Files - Arquitectura del Proyecto

## 📋 Descripción General

OmniFlow Files es un explorador de archivos multi-plataforma para Android que permite:

- **Explorar archivos locales** del dispositivo
- **Compartir archivos via servidor HTTP** con otros dispositivos en la misma red WiFi

Soporta 4 plataformas Android:

- 📱 **Mobile** (Teléfonos y Tablets)
- 📺 **TV** (Android TV)
- ⌚ **Wear** (Wear OS)
- 🚗 **Automotive** (Android Automotive OS)

---

## 🏗️ Estructura de Módulos

```
OmniFlow/
├── :core                    # Lógica de negocio compartida (NO UI)
├── :mobile                  # UI para teléfonos y tablets
├── :tv                      # UI para Android TV
├── :wear                    # UI para Wear OS
└── :automotive              # UI para Android Automotive
```

---

## 📦 Módulo `:core`

### Propósito

Contiene toda la lógica de negocio compartida entre plataformas. **No contiene UI.**

### Estructura

```
core/src/main/java/dall/app/omniflow/core/
├── filesystem/
│   └── FileSystemManager.kt       # Operaciones CRUD del sistema de archivos
├── model/
│   ├── DeviceType.kt              # Enum: MOBILE, TV, WEAR, AUTO
│   ├── FileItem.kt                # Modelo de archivo/carpeta
│   └── ServerState.kt             # Estados del servidor HTTP
├── server/
│   └── EmbeddedServer.kt          # Servidor HTTP embebido (Ktor/Netty)
├── service/
│   └── LocalServerService.kt      # Foreground Service para el servidor
├── utils/
│   ├── DeviceTypeDetector.kt      # Detección del tipo de dispositivo
│   └── NetworkUtils.kt            # Utilidades de red (IP, WiFi)
└── viewmodel/
    ├── ServerViewModel.kt         # ViewModel para el servidor HTTP
    └── LocalFileViewModel.kt      # ViewModel para exploración local
```

### Dependencias

| Librería | Propósito |
|----------|-----------|
| `androidx.lifecycle` | ViewModels y Lifecycle |
| `kotlinx.coroutines` | Operaciones asíncronas |
| `ktor-server-netty` | Servidor HTTP embebido |
| `kotlinx.serialization` | Serialización JSON |

---

## 📱 Módulo `:mobile`

### Propósito

UI para teléfonos y tablets usando **Material 3 Compose**.

### Estructura

```
mobile/src/main/java/dall/app/omniflow/mobile/
├── MobileActivity.kt              # Activity principal
└── ui/
    ├── MobileMainScreen.kt        # Pantalla principal con navegación
    ├── PermissionRequestScreen.kt # Solicitud de permisos
    ├── screens/
    │   ├── FileExplorerScreen.kt  # Explorador de archivos
    │   └── ServerScreen.kt        # Control del servidor
    ├── components/
    │   ├── FileListItem.kt        # Items de archivo (lista/grid)
    │   └── QrCodeImage.kt         # Generador de código QR
    └── theme/
        └── Theme.kt               # Tema Material 3
```

### Características UI

- Bottom Navigation (Explorador / Servidor)
- Vista lista y grid intercambiable
- Selección múltiple de archivos
- Bottom Sheet para opciones de archivo
- Diálogos para crear, renombrar, eliminar
- Código QR para conexión rápida

### Dependencias

| Librería | Propósito |
|----------|-----------|
| `androidx.compose.material3` | UI Material 3 |
| `androidx.compose.material.icons.extended` | Iconos |
| `com.google.zxing` | Generación de QR |

---

## 📺 Módulo `:tv`

### Propósito

UI para Android TV usando **Compose for TV**.

### Estructura

```
tv/src/main/java/dall/app/omniflow/tv/
├── TvActivity.kt                  # Activity principal
└── ui/
    ├── TvMainScreen.kt            # Pantalla principal con TabRow
    ├── screens/
    │   ├── TvFileExplorerScreen.kt    # Explorador con TvLazyVerticalGrid
    │   └── TvServerScreen.kt          # Servidor con QR grande
    ├── components/
    │   └── QrCodeImage.kt         # Generador de código QR
    └── theme/
        └── Theme.kt               # Tema oscuro para TV
```

### Características UI

- Navegación con D-Pad y control remoto
- `TvLazyVerticalGrid` para grid de archivos
- Cards con estado de focus visible
- Elementos grandes para pantallas de TV
- `TabRow` para navegación entre secciones
- QR code de 280dp para escaneo desde lejos

### Dependencias

| Librería | Propósito |
|----------|-----------|
| `androidx.tv.foundation` | Layouts para TV |
| `androidx.tv.material3` | Componentes TV |
| `com.google.zxing` | Generación de QR |

---

## ⌚ Módulo `:wear`

### Propósito

UI para Wear OS usando **Wear Compose**.

### Estructura

```
wear/src/main/java/dall/app/omniflow/wear/
├── WearActivity.kt                # Activity principal
└── ui/
    ├── WearMainScreen.kt          # Pantalla principal minimalista
    ├── screens/
    │   ├── WearFileExplorerScreen.kt  # Explorador con ScalingLazyColumn
    │   └── WearServerScreen.kt        # Botón toggle gigante
    └── theme/
        └── Theme.kt               # Tema AMOLED negro
```

### Características UI

- Diseño ultra minimalista
- `ScalingLazyColumn` con efecto de escalado
- Botones redondos grandes
- Fondo negro para AMOLED (ahorro de batería)
- Navegación inferior simplificada
- Sin código QR (pantalla muy pequeña)

### Dependencias

| Librería | Propósito |
|----------|-----------|
| `androidx.wear.compose.material` | Componentes Wear |
| `androidx.wear.compose.foundation` | Layouts Wear |

---

## 🚗 Módulo `:automotive`

### Propósito

UI para Android Automotive OS usando **Material 3** con elementos extra grandes.

### Estructura

```
automotive/src/main/java/dall/app/omniflow/automotive/
├── AutomotiveActivity.kt          # Activity principal
└── ui/
    ├── AutomotiveMainScreen.kt    # Pantalla principal con NavigationBar
    ├── screens/
    │   ├── AutomotiveFileExplorerScreen.kt  # Explorador con items grandes
    │   └── AutomotiveServerScreen.kt        # Servidor con Parked App
    └── theme/
        └── Theme.kt               # Tema alto contraste
```

### Características UI

- **Parked App**: Solo funciona con vehículo estacionado
- Elementos 2x más grandes que mobile
- Alto contraste para visibilidad en luz solar
- Bottom Navigation con altura de 100dp
- Cards de 64dp de altura para items
- Indicador de estado del vehículo

### Dependencias

| Librería | Propósito |
|----------|-----------|
| `androidx.compose.material3` | UI Material 3 |
| `androidx.compose.material.icons.extended` | Iconos |

---

## 🔄 Patrón MVVM

Todos los módulos implementan el patrón **Model-View-ViewModel**:

```
┌─────────────────────────────────────────────────────────────┐
│                         :core                                │
│  ┌─────────────┐    ┌──────────────────┐    ┌────────────┐  │
│  │   Model     │    │    ViewModel     │    │ Repository │  │
│  │ - FileItem  │◄───│ - ServerViewModel│◄───│ - FileSys  │  │
│  │ - ServerSt. │    │ - LocalFileVM    │    │   Manager  │  │
│  └─────────────┘    └──────────────────┘    └────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │
              ┌───────────────┼───────────────┐
              ▼               ▼               ▼
       ┌──────────┐    ┌──────────┐    ┌──────────┐
       │ :mobile  │    │   :tv    │    │  :wear   │  ...
       │  View    │    │  View    │    │  View    │
       │ Compose  │    │ TV Comp. │    │ Wear C.  │
       └──────────┘    └──────────┘    └──────────┘
```

---

## 📊 Comparativa de UI por Plataforma

| Característica | Mobile | TV | Wear | Automotive |
|---------------|--------|-----|------|------------|
| **Navegación** | Bottom Nav | TabRow | Botones | Bottom Nav |
| **Vista archivos** | Lista/Grid | Grid | Lista | Lista |
| **Tamaño items** | Normal | Grande | Pequeño | Extra Grande |
| **Selección múltiple** | ✅ | ❌ | ❌ | ❌ |
| **Código QR** | 200dp | 280dp | ❌ | ❌ |
| **Tema** | Claro/Oscuro | Oscuro | AMOLED | Alto contraste |
| **Input** | Touch | D-Pad | Touch/Crown | Touch |

---

## 🛡️ Permisos Requeridos

### Todos los módulos

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
```

### Mobile y Automotive (almacenamiento)

```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
```

---

## 🔧 Configuración de Build

### Versiones Comunes

| Config | Valor |
|--------|-------|
| `compileSdk` | 36 |
| `targetSdk` | 35 |
| `minSdk` | 26 (Mobile/TV), 29 (Auto), 30 (Wear) |
| `jvmTarget` | 17 |

### Application ID

Todos los módulos comparten el mismo `applicationId`:

```kotlin
applicationId = "dall.app.omniflow"
```

---

## 📝 Notas de Implementación

1. **ViewModels en `:core`**: Los ViewModels están en el módulo core y se instancian en cada
   Activity usando `by viewModels()`.

2. **Librerías específicas**: Cada módulo usa solo las librerías de UI correspondientes a su
   plataforma.

3. **FileProvider**: El módulo `:mobile` incluye FileProvider para abrir archivos con apps externas.

4. **Parked App (Automotive)**: La app de Automotive solo funciona cuando el vehículo está
   estacionado por seguridad.

5. **AMOLED (Wear)**: El tema de Wear usa fondo negro puro para ahorrar batería en pantallas AMOLED.

---

## 🚀 Próximos Pasos Sugeridos

- [ ] Implementar vista previa de imágenes en el explorador
- [ ] Añadir búsqueda de archivos
- [ ] Implementar copiar/mover archivos
- [ ] Añadir soporte para favoritos
- [ ] Implementar ordenamiento persistente
- [ ] Añadir soporte para archivos comprimidos

---

*Documentación generada para OmniFlow Files v1.0.0*
