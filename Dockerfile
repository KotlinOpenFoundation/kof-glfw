# pinned for reproducible builds
FROM ubuntu:24.04

ENV DISPLAY=":99"
ENV GALLIUM_DRIVER="llvmpipe"
ENV LIBGL_ALWAYS_SOFTWARE="1"
ENV MESA_GL_VERSION_OVERRIDE="4.5"
ENV MESA_GLSL_VERSION_OVERRIDE="450"
ENV KOF_REQUIRE_VULKAN="true"
ENV KOF_REQUIRE_OSMESA="true"

ENV KOTLIN_CLI_NO_WELCOME_BANNER="true"

RUN apt update
# the Kotlin Toolchain wrapper (./kotlin) provisions its own JRE; it needs curl or wget, unzip and tar
RUN apt install -y build-essential cmake git wget unzip tar
RUN apt install -y libwayland-dev libxkbcommon-dev xorg-dev libgl-dev xvfb mesa-utils libvulkan1 mesa-vulkan-drivers libosmesa6

# measures the test coverage
COPY .github/scripts/install-kcov.sh /tmp/
RUN sh /tmp/install-kcov.sh

VOLUME /root/.cache/
VOLUME /root/.konan/

COPY dockerd-entrypoint.sh /usr/local/bin/
RUN chmod +x /usr/local/bin/dockerd-entrypoint.sh

WORKDIR /app

ENTRYPOINT ["dockerd-entrypoint.sh"]
