package org.medtroniclabs.uhis.repo

import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import javax.inject.Inject

class NCDPatientEditRepository @Inject constructor(
    private var apiHelper: ApiHelper,
) {
    suspend fun ncdUpdatePatientDetail(request: HashMap<String, Any>): Resource<HashMap<String, Any>> =
        try {
            val response = apiHelper.ncdUpdatePatientDetail(request)
            if (response.isSuccessful) {
                Resource(state = ResourceState.SUCCESS, response.body()?.entity)
            } else {
                Resource(state = ResourceState.ERROR)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Resource(state = ResourceState.ERROR)
        }
}
