# 🌐 OmniFlow Files

**El primer explorador de archivos verdaderamente multi-dispositivo para el ecosistema Android**

<div align="center">

![Multi-Device Support](https://img.shields.io/badge/Multi--Device-Mobile%20%7C%20TV%20%7C%20Watch%20%7C%20Car-blue)
![Android](https://img.shields.io/badge/Android-Multi--Platform-green)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-purple)
![License](https://img.shields.io/badge/License-MIT-yellow)

</div>

---

## 📱 Descripción

**OmniFlow Files** es un explorador de archivos y servidor HTTP local revolucionario diseñado para funcionar en **todos tus dispositivos Android**, sin importar dónde estés o qué dispositivo uses.

### ✨ Características Principales

- 📂 **Explorador de archivos local** - Navega por todos tus archivos y carpetas
- 🌐 **Servidor HTTP integrado** - Comparte archivos con cualquier dispositivo en tu red WiFi
- 🔄 **Gestión completa** - Crear, renombrar, eliminar, copiar archivos y carpetas
- 🔗 **Conexión instantánea** - Códigos QR para acceso rápido desde otros dispositivos
- 🎨 **UI adaptativa** - Interfaz optimizada para cada tipo de dispositivo

---

## 🎯 Multi-Dispositivo: Una App, Todos tus Dispositivos

### 📱 Mobile - Teléfonos y Tablets
- **Interfaz Material 3** moderna y elegante
- **Vista de lista y cuadrícula** intercambiable
- **Selección múltiple** de archivos
- **Gestos táctiles** intuitivos
- **Temas claro y oscuro**
- **Código QR** para compartir rápidamente

### 📺 TV - Android TV
- **Diseño optimizado para pantalla grande**
- **Navegación con control remoto** (D-Pad)
- **Vista en cuadrícula** adaptada para TV
- **Elementos de UI grandes** y legibles desde lejos
- **Código QR ampliado** (280dp) para escaneo a distancia
- **Tema oscuro** optimizado para visualización en sala

### ⌚ Watch - Wear OS (Smartwatches)
- **Diseño ultra minimalista** para pantalla pequeña
- **Interfaz AMOLED negra** para ahorro de batería
- **Botones redondos grandes** para fácil interacción
- **Navegación con corona digital** y gestos
- **Efecto de escalado** en listas con `ScalingLazyColumn`
- **Control rápido** del servidor HTTP desde tu muñeca

### 🚗 Car - Android Automotive (Sistema de Infoentretenimiento)
- **Parked App** - Solo funciona con vehículo estacionado (seguridad)
- **Elementos extra grandes** (2x más grandes que mobile)
- **Alto contraste** para visibilidad bajo luz solar
- **Interfaz simplificada** para uso vehicular
- **Botones táctiles grandes** para fácil interacción
- **Indicador de estado del vehículo**

---

## 🏗️ Arquitectura Multi-Plataforma

OmniFlow Files utiliza una arquitectura modular avanzada:

```
OmniFlow/
├── 🧩 core          → Lógica de negocio compartida (sin UI)
├── 📱 mobile        → UI para teléfonos y tablets
├── 📺 tv           → UI para Android TV
├── ⌚ wear         → UI para Wear OS
└── 🚗 automotive   → UI para Android Automotive
```

### 🔧 Stack Tecnológico

- **Kotlin** - Lenguaje de programación moderno
- **Jetpack Compose** - UI declarativa para todas las plataformas
- **MVVM** - Patrón arquitectónico Model-View-ViewModel
- **Ktor** - Servidor HTTP embebido de alto rendimiento
- **Coroutines** - Programación asíncrona eficiente
- **Material 3 / TV / Wear Compose** - Componentes UI específicos por plataforma

---

## 🚀 Funcionalidades

### Explorador de Archivos
- ✅ Navegar por carpetas y archivos
- ✅ Crear nuevas carpetas
- ✅ Renombrar archivos y carpetas
- ✅ Eliminar archivos y carpetas
- ✅ Ver información detallada de archivos
- ✅ Abrir archivos con aplicaciones externas (Mobile)
- ✅ Vista de lista y cuadrícula (Mobile/TV)

### Servidor HTTP Local
- ✅ Compartir archivos vía WiFi
- ✅ Servicio en primer plano (Foreground Service)
- ✅ Generación automática de código QR
- ✅ Acceso desde navegadores web
- ✅ Control de inicio/parada del servidor
- ✅ Visualización de IP y puerto
- ✅ Compatible con todos los tipos de archivos

---

## 📊 Comparativa por Plataforma

| Característica | Mobile 📱 | TV 📺 | Watch ⌚ | Car 🚗 |
|----------------|-----------|-------|---------|--------|
| **Navegación** | Bottom Nav | TabRow | Botones | Bottom Nav |
| **Vista Archivos** | Lista/Grid | Grid | Lista | Lista |
| **Tamaño UI** | Normal | Grande | Pequeño | Extra Grande |
| **Selección Múltiple** | ✅ | ❌ | ❌ | ❌ |
| **Código QR** | 200dp | 280dp | ❌ | ❌ |
| **Input** | Touch | D-Pad/Remote | Touch/Crown | Touch |
| **Tema** | Claro/Oscuro | Oscuro | AMOLED Negro | Alto Contraste |

---

## 🛡️ Requisitos del Sistema

### Versiones de Android
- **Mobile**: Android 8.0 (API 26) o superior
- **TV**: Android 8.0 (API 26) o superior
- **Wear**: Android 11 (API 30) o superior
- **Automotive**: Android 10 (API 29) o superior

### Permisos
- 🌐 Acceso a Internet
- 📡 Acceso al estado de red y WiFi
- 📁 Acceso al almacenamiento (Mobile y Automotive)
- 🔔 Servicio en primer plano

---

## 💡 Casos de Uso

### 🏠 En Casa
- **Mobile**: Explora tus archivos desde tu teléfono
- **TV**: Inicia el servidor y visualiza contenido en pantalla grande
- **Watch**: Controla el servidor desde tu muñeca
- **Car**: Accede a documentos mientras estás estacionado en el garaje

### 🏢 En la Oficina
- Comparte archivos rápidamente entre dispositivos sin cables
- Usa el código QR para conexión instantánea
- Accede a documentos desde cualquier dispositivo de la red

### 🚗 En el Vehículo
- Accede a manuales y documentos importantes (solo en modo estacionado)
- Interfaz diseñada para mínima distracción
- Elementos grandes para facilitar la interacción

---

## 🎨 Capturas de Pantalla

### Mobile 📱
*Interfaz Material 3 moderna con navegación inferior y vistas intercambiables*

### TV 📺
*Diseño optimizado para pantalla grande con navegación por control remoto*

### Watch ⌚
*Interfaz minimalista con fondo AMOLED negro para ahorro de batería*

### Car 🚗
*UI de alto contraste con elementos extra grandes para uso en vehículo*

---

## 🔐 Seguridad y Privacidad

- ✅ **Sin permisos de ubicación** - No rastreamos tu ubicación
- ✅ **Sin recopilación de datos** - Tus archivos permanecen privados
- ✅ **Servidor local** - Todo funciona en tu red WiFi local
- ✅ **Sin servicios en la nube** - Control total de tus datos
- ✅ **Modo estacionado** - La app en Automotive solo funciona cuando el vehículo está estacionado

---

## 🛠️ Instalación

### Desde Source
```bash
# Clonar el repositorio
git clone https://github.com/dall-studioficial/OmniFlowFlies.git
cd OmniFlowFlies

# Compilar para Mobile
./gradlew :mobile:assembleDebug

# Compilar para TV
./gradlew :tv:assembleDebug

# Compilar para Wear
./gradlew :wear:assembleDebug

# Compilar para Automotive
./gradlew :automotive:assembleDebug
```

---

## 🤝 Contribuciones

¡Las contribuciones son bienvenidas! Este proyecto está diseñado para demostrar las capacidades multi-dispositivo de Android.

### Áreas de Mejora
- [ ] Vista previa de imágenes
- [ ] Búsqueda de archivos
- [ ] Copiar/mover archivos entre carpetas
- [ ] Soporte para favoritos
- [ ] Ordenamiento persistente
- [ ] Soporte para archivos comprimidos

---

## 📚 Documentación Adicional

- [ARCHITECTURE.md](ARCHITECTURE.md) - Documentación técnica detallada de la arquitectura

---

## 📄 Licencia

Este proyecto está bajo la Licencia MIT. Ver el archivo `LICENSE` para más detalles.

---

## 👨‍💻 Autor

Desarrollado por **DALL Studio Oficial**

---

## ⭐ Reconocimientos

- **Jetpack Compose** - Framework UI de Google
- **Ktor** - Framework de servidor HTTP de JetBrains
- **Material Design** - Sistema de diseño de Google
- **Comunidad Android** - Por el soporte y recursos

---

<div align="center">

**¿Te gusta OmniFlow Files? ¡Dale una ⭐ en GitHub!**

*Una app, todos tus dispositivos Android: Mobile, TV, Watch, Car*

</div>
