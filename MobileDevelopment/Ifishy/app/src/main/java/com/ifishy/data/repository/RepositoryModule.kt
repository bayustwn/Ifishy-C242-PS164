package com.ifishy.data.repository

import android.app.Application
import com.ifishy.api.ApiService
import com.ifishy.data.repository.article.ArticleRepository
import com.ifishy.data.repository.article.ArticleRepositoryImpl
import com.ifishy.data.repository.auth.AuthRepository
import com.ifishy.data.repository.auth.AuthRepositoryImpl
import com.ifishy.data.repository.bookmark.BookmarkRepository
import com.ifishy.data.repository.bookmark.BookmarkRepositoryImpl
import com.ifishy.data.repository.community.CommunityRepository
import com.ifishy.data.repository.community.CommunityRepositoryImpl
import com.ifishy.data.repository.history.HistoryRepository
import com.ifishy.data.repository.history.HistoryRepositoryImpl
import com.ifishy.data.repository.profile.ProfileRepository
import com.ifishy.data.repository.profile.ProfileRepositoryImpl
import com.ifishy.data.repository.scan.ScanRepository
import com.ifishy.data.repository.scan.ScanRepositoryImpl
import com.ifishy.data.repository.upload.UploadRepository
import com.ifishy.data.repository.upload.UploadRepositoryImpl
import com.ifishy.ml.OfflineDiseaseClassifier
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import okhttp3.OkHttpClient
import javax.inject.Named

@Module
@InstallIn(ViewModelComponent::class)
object RepositoryModule {

    @Provides
    @Named("AuthRepository")
    fun provideAuthRepo(apiService: ApiService,context: Application): AuthRepository{
        return AuthRepositoryImpl(apiService,context)
    }

    @Provides
    @Named("UploadRepository")
    fun provideUploadRepo(apiService: ApiService, okHttpClient: OkHttpClient): UploadRepository {
        return UploadRepositoryImpl(apiService, okHttpClient)
    }

    @Provides
    @Named("CommunityRepository")
    fun provideCommunityRepo(
        apiService: ApiService,
        @Named("UploadRepository") uploadRepository: UploadRepository,
        context: Application
    ): CommunityRepository {
        return CommunityRepositoryImpl(apiService, uploadRepository, context)
    }

    @Provides
    @Named("ArticleRepository")
    fun provideArticleRepo(apiService: ApiService,context: Application): ArticleRepository{
        return ArticleRepositoryImpl(apiService,context)
    }

    @Provides
    @Named("ProfileRepository")
    fun provideProfileRepo(
        apiService: ApiService,
        @Named("UploadRepository") uploadRepository: UploadRepository,
        context: Application
    ): ProfileRepository {
        return ProfileRepositoryImpl(apiService, uploadRepository, context)
    }

    @Provides
    @Named("BookmarkRepository")
    fun provideBookmarkRepo(apiService: ApiService,context: Application): BookmarkRepository{
        return BookmarkRepositoryImpl(apiService,context)
    }

    @Provides
    @Named("ScanRepository")
    fun provideScanRepo(
        classifier: OfflineDiseaseClassifier,
        context: Application
    ): ScanRepository {
        return ScanRepositoryImpl(classifier, context)
    }

    @Provides
    @Named("HistoryRepository")
    fun provideHistoryRepo(
        apiService: ApiService,
        @Named("UploadRepository") uploadRepository: UploadRepository,
        context: Application
    ): HistoryRepository {
        return HistoryRepositoryImpl(apiService, uploadRepository, context)
    }

}