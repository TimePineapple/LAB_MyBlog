import { deleteData, getData, postData, putData } from '../http.js'

const experiencesPath = '/experiences'

function experiencePath(id) {
  return `${experiencesPath}/${encodeURIComponent(id)}`
}

export const getExperiences = () => getData(experiencesPath)
export const getExperience = (id) => getData(experiencePath(id))
export const createExperience = (experience) => postData(experiencesPath, experience)
export const updateExperience = (id, experience) => putData(experiencePath(id), experience)
export const deleteExperience = (id) => deleteData(experiencePath(id))
