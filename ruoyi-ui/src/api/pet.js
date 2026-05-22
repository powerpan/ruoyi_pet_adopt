import request from '@/utils/request'

export const petApi = {
  listProfiles: query => request({ url: '/manager/pet/profiles/list', method: 'get', params: query }),
  updateProfile: data => request({ url: '/manager/pet/profiles', method: 'put', data }),
  listPets: query => request({ url: '/manager/pet/pets/list', method: 'get', params: query }),
  listAdoptions: query => request({ url: '/manager/pet/adoptions/list', method: 'get', params: query }),
  auditAdoption: data => request({ url: '/manager/pet/adoptions/audit', method: 'post', data }),
  updateAdoptionStatus: data => request({ url: '/manager/pet/adoptions/status', method: 'put', data }),
  listAdoptionApplications: query => request({ url: '/manager/pet/adoption-applications/list', method: 'get', params: query }),
  updateAdoptionApplicationStatus: data => request({ url: '/manager/pet/adoption-applications/status', method: 'put', data }),
  listAdoptionFollowups: query => request({ url: '/manager/pet/adoption-followups/list', method: 'get', params: query }),
  handleAdoptionFollowup: data => request({ url: '/manager/pet/adoption-followups/handle', method: 'put', data }),
  overview: () => request({ url: '/manager/pet/statistics/overview', method: 'get' })
}
