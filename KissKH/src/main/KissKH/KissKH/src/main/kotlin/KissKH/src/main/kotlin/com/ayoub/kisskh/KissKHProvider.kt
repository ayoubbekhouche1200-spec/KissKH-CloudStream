package com.ayoub.kisskh

import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import com.lagradost.cloudstream3.utils.AppUtils.parseJson
import com.lagradost.cloudstream3.utils.AppUtils.toJson
import com.lagradost.cloudstream3.utils.AppUtils.tryParseJson

class KissKHProvider : MainAPI() {
    override var mainUrl = "https://kisskh.do"
    override var name = "KissKH"
    override val hasMainPage = true
    override val hasDownloadSupport = true

    override val supportedTypes = setOf(
        TvType.AsianDrama,
        TvType.Anime,
        TvType.Movie
    )

    override val mainPage = mainPageOf(
        "&type=1&sub=0&country=2&status=0&order=1" to "Popular C-Drama",
        "&type=1&sub=0&country=2&status=0&order=2" to "Latest Updates",
        "&type=2&sub=0&country=2&status=0&order=1" to "Movies",
        "&type=3&sub=0&country=0&status=0&order=1" to "Anime"
    )

    override suspend fun getMainPage(
        page: Int,
        request: MainPageRequest
    ): HomePageResponse {
        val results = app.get(
            "$mainUrl/api/DramaList/List?page=$page${request.data}"
        ).parsedSafe<Responses>()?.data?.mapNotNull {
            it.toSearchResponse()
        } ?: throw ErrorLoadingException("Unable to load KissKH")

        return newHomePageResponse(request.name, results)
    }

    private fun Media.toSearchResponse(): SearchResponse? {
        val title = title ?: return null
        val id = id ?: return null

        return newTvSeriesSearchResponse(
            title,
            "$mainUrl/Drama/$id",
            TvType.TvSeries
        ) {
            posterUrl = thumbnail
        }
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val response = app.get(
            "$mainUrl/api/DramaList/Search?q=$query&type=0",
            referer = "$mainUrl/"
        ).text

        return tryParseJson<List<Media>>(response)?.mapNotNull {
            it.toSearchResponse()
        } ?: emptyList()
    }

    override suspend fun load(url: String): LoadResponse? {
        val id = url.substringAfterLast("/")

        val res = app.get(
            "$mainUrl/api/DramaList/Drama/$id?isq=false",
            referer = "$mainUrl/"
        ).parsedSafe<MediaDetail>()
            ?: throw ErrorLoadingException("Unable to load drama")

        val episodes = res.episodes?.map { ep ->
            Episode(
                data = Data(
                    res.title,
                    ep.number,
                    res.id,
                    ep.id
                ).toJson(),
                episode = ep.number
            )
        } ?: emptyList()

        return newTvSeriesLoadResponse(
            res.title ?: "KissKH",
            url,
            if (res.type == "Movie" || episodes.size == 1)
                TvType.Movie else TvType.TvSeries,
            episodes
        ) {
            posterUrl = res.thumbnail
            plot = res.description
            year = res.releaseDate?.take(4)?.toIntOrNull()
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val item = parseJson<Data>(data)
        val episodeId = item.epsId ?: return false

        val response = app.get(
            "$mainUrl/api/DramaList/Episode/$episodeId.png?err=false&ts=&time=",
            referer = "$mainUrl/"
        ).parsedSafe<Sources>()

        response?.let {
            listOf(it.video, it.thirdParty).forEach { link ->
                if (!link.isNullOrBlank()) {
                    loadExtractor(
                        link,
                        "$mainUrl/",
                        subtitleCallback,
                        callback
                    )
                }
            }
        }

        return true
    }

    data class Data(
        val title: String?,
        val eps: Int?,
        val id: Int?,
        val epsId: Int?
    )

    data class Sources(
        @JsonProperty("Video") val video: String?,
        @JsonProperty("ThirdParty") val thirdParty: String?
    )

    data class Responses(
        @JsonProperty("data") val data: List<Media>?
    )

    data class Media(
        @JsonProperty("episodesCount") val episodesCount: Int?,
        @JsonProperty("thumbnail") val thumbnail: String?,
        @JsonProperty("id") val id: Int?,
        @JsonProperty("title") val title: String?
    )

    data class Episodes(
        @JsonProperty("id") val id: Int?,
        @JsonProperty("number") val number: Int?
    )

    data class MediaDetail(
        @JsonProperty("description") val description: String?,
        @JsonProperty("releaseDate") val releaseDate: String?,
        @JsonProperty("type") val type: String?,
        @JsonProperty("episodes") val episodes: List<Episodes>?,
        @JsonProperty("thumbnail") val thumbnail: String?,
        @JsonProperty("id") val id: Int?,
        @JsonProperty("title") val title: String?
    )
}
