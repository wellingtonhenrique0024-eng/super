package com.example

import com.example.data.remote.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Test

class M3uParserTest {

    @Test
    fun `parses m3u playlist and classifies live movie and series`() {
        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="globo.br" tvg-logo="https://img.example.com/tv.png" group-title="TV Aberta",Canal Teste HD
            http://painel.example.com:8080/live/user/pass/101.m3u8
            #EXTINF:-1 tvg-logo="https://img.example.com/movie.jpg" group-title="Filmes 4K",Ação Suprema (2025)
            http://painel.example.com:8080/movie/user/pass/202.mp4
            #EXTINF:-1 tvg-logo="https://img.example.com/series.jpg" group-title="Séries",Planeta Azul S01E02
            http://painel.example.com:8080/series/user/pass/303.mkv
        """.trimIndent()

        val items = M3uParser.parse(sampleM3u, "src_test")
        assertEquals(3, items.size)

        assertEquals("live", items[0].mediaType)
        assertEquals("TV Aberta", items[0].category)
        assertEquals("Canal Teste HD", items[0].title)

        assertEquals("movie", items[1].mediaType)
        assertEquals("Filmes 4K", items[1].category)

        assertEquals("series", items[2].mediaType)
        assertEquals(1, items[2].seasonNumber)
        assertEquals(2, items[2].episodeNumber)
        assertEquals("Planeta Azul", items[2].seriesName)
    }
}
